# Changelog

All notable changes are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project
uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.1.0-alpha.2] - 2026-12-09

Second testnet preview: the watch surfaces. Still testnet only (TAZ).

### Added

- Watch Tile: the balance hidden until tapped, the time of the last sync
  with an out-of-date warning after two hours, and a refresh button. The
  Tile uses the colours of the chosen watch theme.
- Phone setting for how long a balance shown on the watch stays visible:
  5, 10 (default), 30 or 60 seconds. It applies to the Tile and the watch
  app, and reaches the watch as a three-byte Data Layer item.
- Watch-face complication (ranged value): a ring that is full right
  after a sync and empty two hours later, with the network unit inside.
  It never shows an amount or any other number. A tap opens the watch
  app.
- Two optional watch faces in Watch Face Format, each its own APK with
  no code: "zecwear Ring" (digital, the freshness ring along the edge and
  the date) and "zecwear Ledger" (analog, a small freshness ring and the
  date). Both use the zecwear complication by default and dim in ambient
  mode. The release workflow builds and signs them with the other APKs.
- "Incoming payment" notification on the watch when the phone counts a
  new incoming transaction. No amount by default; a phone setting (off
  by default) shows it, and only when the watch can tell exactly which
  payment arrived.

### Changed

- The watch app now hides a shown balance again after the reveal time,
  like the Tile.
- The Tile, the complication and notifications are no longer listed in
  the roadmap on the phone.
- Data Layer schema version 2: the summary carries the incoming
  transaction count and the settings item a flags byte. The watch still
  reads version 1 data; a watch app older than this release reports
  that it needs an update.
- New visual identity: an open ring with a dot replaces the Z emblem in
  the watch app, the launcher icons and the notification icon. The yellow
  theme is now called "Amber" (a stored choice carries over), with warm
  yellow and amber colours.
- Redesigned Tile: zecwear mark, a balance card with a masked amount, a
  status dot next to the last update time, a refresh button along the
  bottom edge, and a freshness ring along the screen edge like the
  complication.
- The tagline now reads "Watch-only Wear OS companion for Zcash".

### Known limitations

- The incoming payment notification has not yet been seen for a real
  testnet payment. Its logic is covered by unit tests, and the permission
  prompt and the version 2 data were checked on a device, but no testnet
  faucet could pay out during testing.
- The Tile's refresh button along the bottom edge was only seen on an
  older emulator renderer, which draws a plain button instead.
- The watch faces need Wear OS 4 or later. On a square screen they keep
  their round design.
- A full viewing key also reveals outgoing transactions. Importing an
  incoming viewing key is not possible with the current Zcash Android SDK.
- Periodic background work can stay marked as running after Android kills
  the app, until the app is opened again.

## [0.1.0-alpha.1] - 2026-12-06

First testnet preview. Not for real funds: the app only works on the
Zcash testnet (TAZ).

### Added

- Phone app: import a unified full viewing key (testnet) and sync it in
  view-only mode with the Zcash Android SDK. No seed phrase or spending
  key is ever asked for or stored.
- Background sync every 30 minutes with WorkManager, plus "Sync now".
- The phone shows the balance (spendable and pending, and by pool), sync
  progress and the lightwalletd server it uses.
- A roadmap list in the phone app. Tapping a feature explains it; none of
  them is available yet.
- Phone to watch summary over the Wearable Data Layer: balances, sync
  height and up to five recent transactions (direction, amount, block
  height). No addresses, memos, transaction ids or keys.
- Watch app: balance hidden until tapped, "Spendable" label, how old the
  data is with an "Out of date" warning after two hours, a refresh
  button that asks the phone to sync, and four colour themes.
- Separate phone APKs for arm64-v8a and x86_64.
- Repository hygiene test, backup and device-transfer exclusion rules,
  ktlint, detekt and Android lint in CI.
- Release workflow: a version tag builds and signs the APKs, checks the
  signing certificate, writes SHA-256 checksums, adds build provenance
  attestations and drafts the GitHub release.

### Known limitations

- No Tile, watch-face complication or notifications yet.
- Only a full viewing key can be imported: the SDK has no import for an
  incoming viewing key. A full viewing key also reveals outgoing
  transactions.
- The server is fixed to the testnet server; it cannot be changed yet.
- Periodic background work can stay marked as running after Android kills
  the app, until the app is opened again.

[Unreleased]: https://github.com/acxxcxx/zecwear/compare/v0.1.0-alpha.2...HEAD
[0.1.0-alpha.2]: https://github.com/acxxcxx/zecwear/compare/v0.1.0-alpha.1...v0.1.0-alpha.2
[0.1.0-alpha.1]: https://github.com/acxxcxx/zecwear/releases/tag/v0.1.0-alpha.1
