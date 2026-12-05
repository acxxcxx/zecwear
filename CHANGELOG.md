# Changelog

All notable changes are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project
uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Gradle project with `:shared`, `:app` (phone) and `:wear` (watch)
  modules.
- `Zatoshi` amount type and `WalletSummary` watch payload model with
  unit tests.
- Repository hygiene test that rejects local paths and personal email
  addresses in tracked files.
- Backup and device-transfer exclusion rules for both apps.
- Build, lint, ktlint and detekt checks; contributor documentation.
