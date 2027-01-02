# VoxMesh release checklist

## Build
- [ ] Verify application ID, version name, and version code.
- [ ] Confirm release builds do not depend on local paths.
- [ ] Check signing configuration and exclude credentials from Git.
- [ ] Review declared and runtime permissions.

## PTT behaviour
- [ ] Press and release are each handled once.
- [ ] Cancellation stops capture.
- [ ] Audio focus and lifecycle changes are handled.
- [ ] Permission denial has a recovery path.
- [ ] UI state reflects confirmed transport state.

## Privacy and security
- [ ] Explain microphone use in context.
- [ ] Do not log audio or secrets.
- [ ] Use authenticated encrypted transport when connected to a service.
- [ ] Document retention and deletion for stored recordings.

Record reviewer, build ID, device coverage, unresolved issues, and release/hold decision. A checked item needs test evidence.