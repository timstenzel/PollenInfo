## Task [01-uncached-trivy-scan]

Switch off the GitHub Actions cache of the server gate's Trivy scan, so its 1 GiB-per-day database
entries no longer fill the repository's 10 GB cache space and push out the Gradle caches. The scan
otherwise behaves exactly as before, and the CI documentation says that it runs uncached and why.

### Implementation steps

- [ ] In `.github/workflows/server.yml`, give the `aquasecurity/trivy-action` step `cache: false`, with a comment saying why
- [ ] In `.claude/rules/build-and-ci.md`, note in the server gate's description that Trivy runs without the Actions cache, because its entries fill the cache space Gradle needs
- [ ] In `deploy/README.md` ("Server: `.github/workflows/server.yml`"), say the same in the Trivy step
- [ ] For the handover, list as reviewer checks: no `cache-trivy-*`/`trivy-binary-*` entry appears after the pull request's server run (`gh cache list`), and a later run restores the Gradle cache

### Acceptance criteria

- [ ] The Trivy step in `server.yml` sets `cache: false`; `image-ref`, `severity`, `ignore-unfixed`, `vuln-type`, `exit-code` and the pinned SHA are unchanged
- [ ] `server.yml` is valid YAML
- [ ] `.claude/rules/build-and-ci.md` and `deploy/README.md` mention the uncached scan

### Quality gates

- [ ] `.github/scripts/changed-components-test.sh` passes
- [ ] `./gradlew :server:test` passes (`deploy/` changed; needs Docker)
