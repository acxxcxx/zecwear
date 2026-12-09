# Threat model

This document grows with the project. It covers how the phone app
stores the viewing key, background sync, and what the phone shares with
the watch over the Wearable Data Layer.

## Assets

| Asset | Why it matters |
|---|---|
| Unified full viewing key (UFVK) | Reveals every incoming and outgoing transaction of the account, with amounts and memos. It cannot spend. |
| Synced wallet data | Balances and transaction history derived from the UFVK. |
| Watch summary | Balances, sync heights and up to five recent transactions, copied to the watch. |

The zecwear watch faces are Watch Face Format packages: XML and images, no code. They cannot
read the summary; they only draw what the zecwear complication provides, which is the data
freshness and the network unit, never an amount.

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

## Phone to watch (Data Layer)

The phone publishes one Data Layer item, `/zecwear/v1/summary`, after a
sync reaches the chain tip. Its content is fixed by a versioned binary
codec in `:shared` and holds only:

- network, spendable and pending balance in zatoshi;
- scanned height, chain tip height and the time of the snapshot;
- the number of incoming transactions the phone knows for the account
  (schema version 2), so the watch can notice a new payment;
- up to five recent transactions: direction, amount, mined height.

No key, address, memo or transaction id can be encoded; a unit test
checks the exact payload size so a new field cannot slip in unnoticed.

Where the summary is kept:

- Google Play services stores the item on the phone and on the watch
  and delivers it only to the app with the same application id and
  signing key on paired devices.
- The watch app caches the last summary in its no-backup storage and
  shows the balance only after a tap.
- The Tile shows the same cached summary, also hidden until a tap. A
  shown balance hides again after the reveal time (default 10 seconds).
  While the Tile is on screen the watch clock hides it (a dynamic
  visibility in the Tile layout); a later frame of the Tile timeline keeps
  it hidden when the Tile is shown again. Both happen even if the app
  process is gone. A redraw never reveals the balance by itself: only a
  tap on the Tile currently on screen does.
- The complication sits on the watch face, where anyone can glance at it
  and no tap can hide it again, so it never shows an amount: only a ring
  that is full right after a sync and empty two hours later, with the
  network unit inside. It shows no number at all, so nothing on it can be
  mistaken for an amount. A unit test fails if its state gains an amount
  field.
- When the incoming count goes up, the watch shows an "incoming payment"
  notification. It has no amount unless the user turns on "Show the
  amount in watch notifications" on the phone (off by default). Even
  then the amount appears only when the watch can tell exactly which
  payment arrived, and the public version of the notification, used
  where content is hidden, never has one. The count identifies no
  transaction: it reveals how many payments the account has received,
  which the recent list already partly shows.

The phone also publishes `/zecwear/v1/settings` when the user changes a
watch setting. It is always three bytes: a schema version, the reveal
time in seconds (3 to 120) and a flags byte whose only defined bit
allows the amount in notifications. Unknown bits are rejected. It holds
no wallet data.

The watch can send `/zecwear/v1/refresh` with an empty body. The phone
answers by asking for one background sync; repeated requests collapse
into the single pending one.

**Remaining risks:**

| Risk | Status |
|---|---|
| Anyone who unlocks the watch can tap to see the balance. | Accepted for v0.1. Watch screen lock is the user's control; a shown balance hides again after the reveal time. |
| Play services keeps a copy of the summary outside zecwear's storage. | Accepted; it holds no key, address, memo or transaction id. |
| A summary from an older or newer app version. | Rejected by the codec; the watch keeps its last good summary. |
