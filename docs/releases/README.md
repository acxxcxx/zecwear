# Releases

Pushing a tag `vX.Y.Z` (or `vX.Y.Z-suffix` for a pre-release) runs
[`release.yml`](../../.github/workflows/release.yml). It:

1. checks that the tag matches `versionName` in `app`, `wear` and both
   watch face modules;
2. builds the release APKs and signs them with the release key;
3. fails if any APK is signed with a different certificate;
4. writes `SHA256SUMS.txt` and a build provenance attestation;
5. creates a **draft** GitHub release with the APKs and checksums.

The draft is checked and published by hand.

Release notes come from `docs/releases/<tag>.md` when that file exists,
otherwise from the tag's section in [CHANGELOG.md](../../CHANGELOG.md).
Checksums, the certificate fingerprint and the verification command are
added automatically.

## Repository setup (maintainer)

The job runs in the `release` environment and reads these secrets:

| Secret | Value |
|---|---|
| `ZECWEAR_KEYSTORE_BASE64` | The release keystore, base64-encoded |
| `ZECWEAR_STORE_PASSWORD` | Keystore password (also used as the key password) |
| `ZECWEAR_KEY_ALIAS` | Key alias |

The keystore is restored to the runner's temporary folder and deleted
after the build. It is never attached to a release or an artifact.

## Verifying a download

```
sha256sum -c SHA256SUMS.txt
gh attestation verify zecwear-watch-X.Y.Z.apk --repo acxxcxx/zecwear
```
