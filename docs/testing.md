# Automated testing gate

For a development confidence check:

```bash
./scripts/pre-manual-qa.sh --fast
```

Fast mode runs architecture guards, focused unit tests, the complete JVM suite,
Food and Market debug assemblies, and `git diff --check`. It deliberately skips
clean builds, lint, and release assemblies.

Before starting device/manual QA, run the full gate:

```bash
./scripts/pre-manual-qa.sh
```

The full gate runs architecture guards, focused and complete JVM tests, lint,
clean Food and Market debug/release builds, post-clean target tests/lint, APK
verification, and Git structural checks.

Passing either script does **not** replace device/manual QA. The scripts verify
automated behavior, build health, and architecture boundaries before manual
testing begins.
