#!/usr/bin/env python3
"""Check the standard combined Moto DEV APK against its approved loopback HTTPS packaging."""
import argparse
import hashlib
import re
import subprocess
import tempfile
from pathlib import Path
from zipfile import ZipFile

PACKAGE = "com.creativemind.woodenapple"
ORIGIN = "https://127.0.0.1:18449/"
CONFIG_RESOURCE = "xml/bazaarilla_desktop_https"
CA_RESOURCE = "raw/bazaarilla_desktop_ca"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def command(*args):
    return subprocess.check_output([str(arg) for arg in args], text=True, stderr=subprocess.PIPE)


def sha256(path):
    with path.open("rb") as file:
        return hashlib.file_digest(file, "sha256").hexdigest()


def resource_id(resources, name):
    match = re.search(r"spec resource (0x[0-9a-f]+) " + re.escape(PACKAGE + ":" + name) + r":", resources)
    require(match is not None, f"Missing compiled resource {name}")
    return match.group(1)


def build_config(apk, dexdump):
    descriptor = "Lcom/thinking/customerorder/dev/BuildConfig;"
    with ZipFile(apk) as archive, tempfile.TemporaryDirectory() as directory:
        for name in archive.namelist():
            if not re.fullmatch(r"classes\d*\.dex", name):
                continue
            data = archive.read(name)
            if descriptor.encode() not in data:
                continue
            dex = Path(directory) / name
            dex.write_bytes(data)
            output = command(dexdump, dex)
            start = output.find(f"Class descriptor  : '{descriptor}'")
            if start >= 0:
                fields = output[start:].split("Direct methods", 1)[0]
                return dict(re.findall(
                    r"name\s+: '([^']+)'\s*\n\s*type\s+: '[^']+'\s*\n\s*access\s+: [^\n]+\n\s*value\s+: ([^\n]+)",
                    fields,
                ))
    raise ValueError("Customer BuildConfig class was not found in the APK")


def verify(args):
    apk = args.apk
    require(sha256(apk) == args.sha256.lower(), "APK SHA-256 does not match the approved artifact")
    aapt = args.build_tools / "aapt"
    signer = args.build_tools / "apksigner"
    dexdump = args.build_tools / "dexdump"
    signature = command(signer, "verify", "--print-certs", apk)
    digests = re.findall(r"Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]+)", signature)
    require([digest.lower() for digest in digests] == [args.signer_sha256.lower()], "APK signing identity differs from approval")
    badging = command(aapt, "dump", "badging", apk)
    require(f"package: name='{PACKAGE}'" in badging, "APK application ID is not the standard Customer package")
    fields = build_config(apk, dexdump)
    expected = {
        "API_BASE_URL": f'"{ORIGIN}"',
        "APPLICATION_ID": f'"{PACKAGE}"',
        "BUILD_TYPE": '"debug"',
        "SANDBOX_PAYMENT_ALLOWED": "false",
        "SUPPLY_TAX_QA": "false",
    }
    for key, value in expected.items():
        require(fields.get(key) == value, f"Unexpected or absent BuildConfig field {key}")

    manifest = command(aapt, "dump", "xmltree", apk, "AndroidManifest.xml")
    require(re.search(r"android:usesCleartextTraffic\([^)]*\)=\(type 0x12\)0x0(?:\s|$)", manifest),
            "Manifest must explicitly disable cleartext traffic")
    resources = command(aapt, "dump", "resources", apk)
    config_id = resource_id(resources, CONFIG_RESOURCE)
    ca_id = resource_id(resources, CA_RESOURCE)
    require(re.search(r"android:networkSecurityConfig\([^)]*\)=@" + re.escape(config_id) + r"(?:\s|$)", manifest),
            "Manifest must select the dedicated Moto HTTPS configuration")
    compiled = command(aapt, "dump", "xmltree", apk, "res/" + CONFIG_RESOURCE + ".xml")
    actual = [re.sub(r" \(line=\d+\)$", "", line) for line in compiled.strip().splitlines()]
    expected_config = [
        "E: network-security-config",
        "  E: base-config",
        "    A: cleartextTrafficPermitted=(type 0x12)0x0",
        "    E: trust-anchors",
        "      E: certificates",
        '        A: src="system" (Raw: "system")',
        "  E: domain-config",
        "    A: cleartextTrafficPermitted=(type 0x12)0x0",
        "    E: domain",
        "      A: includeSubdomains=(type 0x12)0x0",
        '      C: "127.0.0.1"',
        "    E: trust-anchors",
        "      E: certificates",
        f"        A: src=@{ca_id}",
    ]
    require(actual == expected_config, "Compiled network security policy differs from the loopback-only strict policy")
    ca = args.ca.read_bytes()
    require(re.fullmatch(rb"-----BEGIN CERTIFICATE-----[A-Za-z0-9+/=\s]+-----END CERTIFICATE-----", ca.strip()),
            "The approved CA file must contain a single public certificate")
    with ZipFile(apk) as archive:
        require(archive.read("res/" + CA_RESOURCE + ".pem") == ca, "Embedded public CA differs from the approved desktop CA")
    command("openssl", "verify", "-CAfile", args.ca, "-verify_ip", "127.0.0.1", args.leaf_cert)
    print(f"PASS: {apk.name} SHA-256 {args.sha256.lower()}")
    print(f"PASS: {PACKAGE}, signer {args.signer_sha256.lower()}, DEV origin {ORIGIN}")
    print("PASS: cleartext disabled; system trust generally and dedicated public CA only for 127.0.0.1")
    print("PASS: current public DEV leaf certificate validates against the approved CA and loopback IP")
    print("PASS: sandbox payment and supply-tax QA disabled")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--sha256", required=True, help="Exact owner-approved APK digest")
    parser.add_argument("--signer-sha256", required=True, help="Previously approved signing certificate digest")
    parser.add_argument("--build-tools", required=True, type=Path, help="Installed Android SDK build-tools version directory")
    parser.add_argument("--ca", required=True, type=Path, help="Approved desktop PUBLIC CA certificate")
    parser.add_argument("--leaf-cert", required=True, type=Path, help="Existing DEV server PUBLIC leaf certificate")
    args = parser.parse_args()
    try:
        verify(args)
    except (ValueError, OSError, KeyError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"FAIL: {error}\n")


if __name__ == "__main__":
    main()
