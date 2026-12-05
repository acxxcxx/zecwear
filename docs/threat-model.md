# Threat model

This document grows with the project. It currently covers how the phone
app stores the viewing key. The watch side and the Data Layer protocol
are added when they are built.

## Assets

| Asset | Why it matters |
|---|---|
| Unified full viewing key (UFVK) | Reveals every incoming and outgoing transaction of the account, with amounts and memos. It cannot spend. |
| Synced wallet data | Balances and transaction history derived from the UFVK. |

zecwear never handles a seed phrase or a spending key.

## Viewing key storage (phone)

**Decision (v0.1):** zecwear keeps no copy of the UFVK of its own. The
key is passed to the Zcash Android SDK once, on import, and the SDK
stores the account in its wallet database.

Where that database lives and how it is protected:

- In the app's private storage, in the no-backup directory. Other apps
  cannot read it without root.
- Backups and device transfers are switched off (`allowBackup="false"`)
  and every domain is excluded in the data extraction rules.
- The storage is encrypted at rest by the device (file-based
  encryption on devices that launched with Android 10 or later), and is
  unreadable until the user unlocks the phone after a restart.

**Why no extra encryption layer:** the SDK keeps its own copy of the
key in plain form inside its database, and that database cannot be
encrypted by the app. An additional copy encrypted with an Android
Keystore key would add a second place where the key exists without
removing the first one. Fewer copies is the safer choice.

**Remaining risks:**

| Risk | Status |
|---|---|
| Rooted or compromised phone can read the database. | Accepted. Out of reach of an app. |
| Debug builds can be read over USB with `run-as`. | Accepted for testnet debug builds. Release builds are not debuggable. |
| Older devices (minSdk 27) may use full-disk encryption or none. | Accepted; documented. |
| The SDK writes the key to logs. | Checked on a real device during sync: not seen. Re-check on each SDK update. |

## Background sync

A WorkManager job syncs the account every 30 minutes while the device
is online and the battery is not low. It uses the same synchronizer as
the phone screen and sends nothing except the normal lightwalletd
requests.
