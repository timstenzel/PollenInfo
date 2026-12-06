# CI cache — Requirements

## Problem Statement

CI gates fail every now and then and pass when the same commit is re-run. In the three such failures
of 5 and 6 December 2026 (server gate on `fa637c8` and `5467286`, Android gate on `6570ca6`), no test
failed: Gradle stopped about 20 seconds in because it could not resolve the Kotlin Multiplatform
plugin (`Plugin [id: 'org.jetbrains.kotlin.multiplatform', version: '2.4.21'] was not found`). Each
of those runs started without a Gradle cache ("Basic caching did not find an entry to restore") and
had to download every plugin and dependency, so any short outage of Maven Central or the Gradle
Plugin Portal fails the gate.

The Gradle cache is missing because the repository's GitHub Actions cache is full. The Trivy step of
the server gate caches its vulnerability databases under a daily key (`cache-trivy-<date>`), about
1 GiB per entry, saved once per pull request ref and day, plus the Trivy binary. On 6 December the
repository held 19 cache entries, all from Trivy, 10.4 GiB in total: over GitHub's 10 GB limit per
repository, so GitHub evicted the Gradle caches, and every Gradle run in every workflow started cold.

## Solution

The server gate's Trivy scan no longer uses the GitHub Actions cache: it downloads its databases
fresh on each run, which also keeps the scan on the newest vulnerability data. The repository's
cache space is left to Gradle again, so Gradle runs restore their dependencies instead of
downloading them, become faster and stop depending on the package repositories being reachable at
that moment. The existing Trivy cache entries were deleted once by hand (6 December 2026) so the
Gradle cache could fill right away. The CI documentation records that Trivy runs without a cache
and why.

## User Stories

1. As the maintainer, I want CI gates to stop failing for reasons unrelated to my change, so that a red check means something.
2. As the maintainer, I want Gradle in CI to restore its cached dependencies, so that a short outage of a package repository does not fail a gate.
3. As the maintainer, I want CI runs to be faster with a warm Gradle cache, so that pull requests get their checks sooner.
4. As the maintainer, I want the Trivy scan to keep failing on fixable critical vulnerabilities exactly as before, so that the image stays checked.
5. As the maintainer, I want the Trivy scan to use the current vulnerability data on every run, so that a cached database cannot hide a new vulnerability.
6. As the maintainer, I want the reason for scanning without a cache written down, so that nobody turns the cache back on and fills the cache space again.

## User Acceptance Tests

1. Given the changed server workflow, when the server gate runs on a pull request, then the Trivy step saves no cache entry (no `cache-trivy-*` or `trivy-binary-*` key appears in the repository's caches).
2. Given the changed server workflow, when an image with a fixable critical vulnerability is scanned, then the gate still fails (the scan's severity, unfixed and exit-code settings are unchanged).
3. Given a Gradle cache saved by a run on `develop`, when a later pull request into `develop` runs a gate, then its Gradle setup restores that cache.
4. Given the CI documentation, when the maintainer reads the server gate's description, then it says that Trivy runs without the Actions cache and why.

## Definition of Done

- All user acceptance tests pass (1 and 3 checked on the pull request's CI runs by the reviewer).
- The scan's behaviour is otherwise unchanged; the action stays pinned by commit SHA.
- `.claude/rules/build-and-ci.md` and `deploy/README.md` describe the uncached scan.
- All required CI checks pass on the pull request.

## Out of Scope

- Retries or mirrors for Gradle's dependency downloads.
- Moving Gradle to the commercial cache provider of `setup-gradle`.
- Any change to the scan's severity, the image or the other gates.
- The failing dependency-update pull requests (#25, #27, #29); they are separate features.

## Further Notes

- `aquasecurity/trivy-action` v0.36.0 caches by default (`cache: 'true'`): its own `actions/cache`
  step for the database directory, and `setup-trivy`'s cache for the binary. `cache: false`
  switches off both.
- Trivy 0.70 downloads its databases from `mirror.gcr.io` first and falls back to `ghcr.io`.
