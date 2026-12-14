# Automated testing gate

For a development confidence check:

```bash
./scripts/pre-manual-qa.sh --fast
```

Fast mode runs architecture guards, focused unit tests, the complete JVM suite,
fixed FOOD, fixed MARKET and combined Customer debug assemblies, and `git diff --check`. It deliberately skips
clean builds, lint, and release assemblies.

Before starting device/manual QA, run the full gate:

```bash
./scripts/pre-manual-qa.sh
```

The full gate runs architecture guards, focused and complete JVM tests, lint,
clean fixed FOOD, fixed MARKET and combined Customer debug/release builds, post-clean target tests/lint, APK
verification, and Git structural checks.

Passing either script does **not** replace device/manual QA. The scripts verify
automated behavior, build health, and architecture boundaries before manual
testing begins.


## Required Customer startup and session regressions

Run the lifecycle matrix before accepting any Customer change that touches launch,
root navigation, authentication, channel preferences or account reset. Use the
standard combined `app-customer` package `com.creativemind.woodenapple` for device
verification and the three-target full gate for build regressions.

1. Press Home and reopen the same task.
2. Remove the task from Recents and reopen.
3. Force-stop and reopen.
4. Kill the background process while Android retains its task, then reopen.
5. Reboot the test device and reopen.
6. Reopen with a genuinely expired access credential against a controlled service.
7. Reopen offline with a valid saved session.
8. Restore connectivity and reopen. Confirm protected requests and visible content recover.
9. Reopen with FOOD as the visible Home preview and MARKET as the shopping channel.
10. Repeat with MARKET visible and FOOD as the shopping channel.

For both mismatch directions, confirm the shopping setting stays intact and that
Cart uses the scope of the existing entry point. Cover missing and invalid saved
previews, scoped Back navigation, and both fixed app targets. Confirm startup
restores the correct preview before drawing Home.

Use synchronized HTTP tests to hold a protected response across a fresh sign-in,
including a replacement that receives the same bearer. Test simultaneous 401s,
a 401 for the current session, public and tokenless requests, 403, transport
failures, server errors, explicit logout, fresh sign-in and account switching.
Assert that only a 401 for the current session ends it and that account teardown
runs once. Verify session and preview isolation between accounts.

Create a uniquely named evidence directory for each run. Record the source
revision, build configuration, application ID, APK SHA-256, device and OS, plus
sanitized lifecycle, route and status evidence. Preserve all previously accepted
screenshots and verification artifacts. Use synthetic credentials or owner-entered
sign-in. Keep credentials and personal data out of screenshots and diagnostics.
