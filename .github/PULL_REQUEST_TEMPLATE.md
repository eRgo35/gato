## Summary

<!-- What does this change and why? Link the issue: "Fixes #N" or "Refs #N". -->

## How was it verified?

<!-- Commands you ran, emulator or device checks, screenshots (emulator captures must be labelled as such). -->
<!-- Say plainly what you could NOT verify, e.g. "not tried on a physical phone". -->

## Checklist

- [ ] `./gradlew testDebugUnitTest lintDebug assembleRelease` passed locally
- [ ] Behaviour changes have tests (screen tests for UI changes) and bug fixes include a regression test
- [ ] New strings are in both English and Polish
- [ ] Commits follow Conventional Commits
- [ ] `CHANGELOG.md` (`[Unreleased]`) and documentation updated for user-visible changes
- [ ] No keystores, tokens or other secrets are included
- [ ] No internet access, telemetry or new permissions (or the change is discussed in the linked issue)
