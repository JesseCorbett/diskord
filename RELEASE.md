# Release Process

Diskord uses a single-branch (`main`), tag-driven release workflow. Maven Central publishing runs from **GitLab CI**, while **GitHub Actions** mirrors verification (including macOS Arm64 native tests), builds snapshots, deploys GitHub Pages Dokka docs, and creates GitHub Releases.

---

## Versioning Rules

Version resolution is handled automatically in [build.gradle.kts](build.gradle.kts):

1. **Manual override**: `-PdiskordVersionOverride=<version>` takes precedence if supplied.
2. **Release tag**: On a tag matching `v?\d+\.\d+\.\d+(-.+)?` (e.g., `6.0.0`, `v6.0.0`, `6.0.0-rc.1`), the version resolves to the tag with any leading `v` stripped.
3. **Snapshot on `main`**: On pushes to `main`, `diskordVersion` from `gradle.properties` automatically gets `-SNAPSHOT` appended (unless it already ends with `-SNAPSHOT`).
4. **Local / PR builds**: Uses `diskordVersion` from `gradle.properties` as-is.

---

## Snapshots

Every push to `main` automatically:
1. Runs `./gradlew check` on GitLab CI and GitHub Actions (plus macOS native tests on GitHub).
2. Publishes a `-SNAPSHOT` build of all 5 library modules (`diskord-models`, `diskord-util`, `diskord-rest`, `diskord-gateway`, `diskord-bot`) and all KMP targets (JVM, JS, WasmJs, WasmWasi for `diskord-models`, macOS Arm64, Linux x64/Arm64, Windows x64) to Maven Central Snapshots from GitLab CI (`publish-snapshot`).

---

## Cutting a Release

### 1. Pre-release Checklist
- Ensure `main` is green on both GitLab CI and GitHub Actions.
- Update `diskordVersion` in `gradle.properties` to the target release version (e.g., `6.0.0`).
- Update `CHANGELOG.md` with the release date and summary of changes.
- Update version snippets in `README.md` if needed.
- Optionally run the manual `integration-test` job against a test Discord server.
- Commit and push these changes to `main`.

### 2. Tag & Push
Create and push a semver tag (with or without a `v` prefix, e.g., `6.0.0` or `v6.0.0`):

```bash
git tag 6.0.0
git push origin 6.0.0
# If mirroring to GitHub manually:
git push github 6.0.0
```

### 3. Automated Pipeline Actions on Tag Push
- **GitLab CI** (`.gitlab-ci.yml`):
  1. `check` — Runs `./gradlew check --stacktrace` across all targets.
  2. `publish-release` — Runs `./gradlew publishAndReleaseToMavenCentral --no-configuration-cache --stacktrace` via `com.vanniktech.maven.publish`.
  3. `gitlab-release` — Creates the GitLab Release entry once Maven Central publishing succeeds.
  4. `pages` — Generates multi-module Dokka HTML (`./gradlew dokkaGeneratePublicationHtml`) and deploys to GitLab Pages.
- **GitHub Actions** (`.github/workflows/ci.yml`):
  1. `check` & `check-macos` — Runs Linux + macOS Arm64 verification.
  2. `github-release` — Creates the GitHub Release with auto-generated release notes.
  3. `pages` — Generates Dokka HTML and deploys to GitHub Pages.

### 4. Post-release
- Bump `diskordVersion` in `gradle.properties` to the next planned version (e.g., `6.0.1` or `6.1.0`) on `main` so subsequent `main` commits publish snapshots under the next version rather than the just-released one.

---

## Required CI Configuration

### GitLab CI/CD Variables (Protected & Masked where supported)
| Variable | Purpose |
| --- | --- |
| `ORG_GRADLE_PROJECT_mavenCentralUsername` | Sonatype Central Portal user token username |
| `ORG_GRADLE_PROJECT_mavenCentralPassword` | Sonatype Central Portal user token password |
| `GPG_SIGNING_KEY_BASE64` | Single-line base64-encoded ASCII-armored GPG private key (`gpg --export-secret-keys --armor <KEY_ID> \| base64 \| tr -d '\n'`) |
| `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword` | GPG key passphrase (omit if key has no passphrase) |
| `TEST_BOT_TOKEN`, `TEST_GUILD_ID`, `TEST_CHANNEL_ID` | Optional; used only by the manual `integration-test` job |

> **Note**: Make sure release tags (e.g., `*` or `v*` / `[0-9]*`) are **Protected Tags** in GitLab (`Settings → Repository → Protected tags`) so protected CI variables are available to `publish-release`.

### GitHub Actions Settings
- Enable **GitHub Pages** with source set to **GitHub Actions** (`Settings → Pages`).
- Optional: set `TEST_BOT_TOKEN` (secret) and `TEST_GUILD_ID` / `TEST_CHANNEL_ID` (variables) to run the manual `Live Integration Tests` workflow dispatch.
