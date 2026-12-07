# Finman

An Android expense tracker that logs transactions by itself, reading the bank notifications you already get.

No statement uploads, no bank logins, no cloud account. A bank message arrives, Finman parses the amount, shows a small bottom sheet, and one tap later the transaction is in your ledger. On first launch it walks you through the two Android switches it needs, no Settings archaeology.

<p>
  <img src="docs/screenshots/home.png" width="300" alt="Month overview with category breakdown and day-grouped transactions" />
  <img src="docs/screenshots/popup.png" width="300" alt="Bottom sheet shown when a bank notification is parsed" />
</p>

## Features

**Guided first run**
- A setup screen lists the two things Finman needs, explains each in one line, and opens the exact Settings page — Finman's own notification-access page via `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` on API 30+.
- Status is re-read every time you return to the app, so the switch visibly flips to **On**, and the start button stays disabled until both are on.
- Skipping is allowed; the home screen keeps a *Finish setup* banner until the switches are on.

**Automatic capture**
- A `NotificationListenerService` reads notifications from any app, so HDFC, ICICI, SBI, Axis, GPay, Paytm — whatever sends the message — all work with no per-bank setup.
- The amount parser handles `₹`, `Rs`, `Rs.` and `INR`, lakh-style grouping (`₹1,00,000`), non-breaking spaces, and separates credits from debits.
- Promotional noise, OTPs, failed, reversed and insufficient-funds messages are rejected before they ever reach you.

**One-tap confirmation**
- The parsed amount is shown as a bottom sheet over whatever you were doing: big amount, merchant, six category pills, an optional note, and two actions.
- Nothing is written to the database until you press **Save transaction**.

**Month overview**
- Hero card: total spent, total received and net for the selected month, plus a bar showing spend as a share of everything that moved.
- Month switcher in the header, and a running count of entries for the month.

**Category breakdown**
- Spending grouped by category, biggest first, each row with amount and percentage of the month's spend.
- Bars are proportional, so the split is readable at a glance. The card follows the active date filter.

**Date jump**
- **Pick a date** opens the Material date picker and takes you straight to that day's transactions — the month switches automatically, so dates outside the current month work too.
- The list collapses to that single day, category breakdown included; **All month** clears the filter.

<p>
  <img src="docs/screenshots/date-picker.png" width="280" alt="Material date picker used to jump to a day" />
  <img src="docs/screenshots/day-filter.png" width="280" alt="Single-day view with its own category breakdown" />
</p>

**CSV export**
- The share icon exports the visible month as CSV (`Date,Type,Amount,Merchant,Note,Category,Source App`) through the system share sheet, so it goes to Drive, email, or the Files app without extra permissions.

**List and cleanup**
- Transactions are grouped by day, newest first, with time, merchant, category and note.
- Delete any row with the trash icon.

**Design details**
- Light and dark themes that follow the system, a warm paper palette with a single deep-green accent, tabular figures so amounts line up, and Indian number grouping (`₹1,00,000`).
- Built entirely with Jetpack Compose and Material 3.

**Private by construction**
- No internet permission in the manifest. No analytics, no SDKs, no accounts. Everything lives in a local Room database.

## How it works

```
bank notification (any app)
        │
        ▼
TransactionNotificationListener   NotificationListenerService
        │
        ▼
BankRegexRegistry                 amount / type / merchant, negative-keyword filter
        │  ParsedTransaction
        ▼
OverlayActivity                   translucent activity + Compose bottom sheet
        │  Save → category, note
        ▼
Room  (finman_db)  ──►  HomeScreen  (summary, categories, date filter, CSV export)
```

The parser is deliberately dumb and predictable: one regex rule for the amount, keyword checks for debit/credit, and a merchant guess from `at / to / paid to`. Every rejection is logged with a reason, so a missing transaction can be diagnosed from `adb logcat` alone.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose, Material 3, Compose BOM 2026.12.00 |
| Build | Gradle 9.3.1, AGP 9.1.0, KSP |
| Persistence | Room 2.8.5, DataStore Preferences 1.3.0 |
| Architecture | Single `:app` module, MVVM with use cases and a hand-rolled `AppContainer` |
| SDKs | `minSdk 26`, `targetSdk 37`, `compileSdk 37` |
| Tests | JUnit 4 — 6 unit tests |

## Install

Finman ships as a single signed APK — no Play Store, no Android Studio.

1. Copy `app-release.apk` to the phone ([download link](https://github.com/dev-064/finman/releases/tag/v1.0.0), or build it below) and open it. Android asks once to allow installs from the app you opened it from.
2. Launch Finman. The first screen is the setup below.

<p>
  <img src="docs/screenshots/onboarding.png" width="300" alt="First-run setup screen with two permission steps and live On/Off status" />
</p>

### First-run setup

Android does not allow an app to grant these two abilities with a dialog, so Finman deep-links to the exact page instead of leaving you to search Settings:

| Step | What happens | What you tap |
| --- | --- | --- |
| 1. Notification access | Opens **Finman → Allow notification access** directly (API 30+) | Turn the switch on |
| 2. Display over other apps | Opens the overlay list | Tap **Finman**, then allow |

Each row shows **Off / On**, updates the moment you come back to the app, and **Start tracking** unlocks only when both are on. **Skip for now** still lets you in — the home screen then shows a *Finish setup* banner with the same shortcuts, so nothing is a dead end.

## Build from source

Requirements: JDK 17+ (AGP 9 also accepts newer JDKs), the Android SDK with platform 37 and build-tools 36.0.0.

```bash
git clone <this-repo>
cd finman
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # installs on the connected device
adb shell am start -n com.example.finman/.presentation.MainActivity
```

A signed release build (this is the one to hand to someone):

```bash
cp keystore.properties.example keystore.properties   # then fill in real values
keytool -genkeypair -keystore keystore/finman-release.jks -alias finman \
  -keyalg RSA -keysize 2048 -validity 10000
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
```

`keystore.properties` and `*.jks` are git-ignored. Keep the keystore: every future update must be signed with the same key or Android refuses to install it over the old version. Without `keystore.properties` the release build falls back to the debug key so CI still produces an APK.

### Grant the switches from a terminal (optional)

The setup screen is the normal path; these commands do the same thing for scripted installs:

```bash
# notification access
adb shell cmd notification allow_listener \
  com.example.finman/com.example.finman.service.TransactionNotificationListener

# draw the confirmation sheet over other apps
adb shell appops set com.example.finman SYSTEM_ALERT_WINDOW allow
```

The same switches exist in the system UI: **Settings → Notifications → Device & app notifications → Finman** and **Settings → Apps → Finman → Display over other apps**.

## Test the pipeline without a bank

Post a fake bank notification from your machine:

```bash
adb shell 'cmd notification post -S bigtext -t "HDFC Bank" finmantest "Rs 1,250 debited from A/c XX1234 at AMAZON"'
```

Keep the whole remote command inside single quotes — `adb shell` re-splits arguments, so unquoted `-t "HDFC Bank"` arrives as title `HDFC` and text `Bank`, and the parser correctly (but confusingly) finds no amount.

Watch the flow:

```bash
adb logcat -s FinmanNotify FinmanParse FinmanOverlay
```

```
FinmanNotify:  posted pkg=com.android.shell key=...
FinmanParse:   parsed amount=1250.0 type=DEBIT merchant=AMAZON
FinmanOverlay: shown amount=1250.0 type=DEBIT merchant=AMAZON
FinmanOverlay: saved id=12 amount=1250.0 category=FOOD
```

Rejections are explicit too: `skip pkg=... reason=negative_keyword(otp)`, `reason=no_amount_match rule=...`, `drop pkg=... reason=parse_returned_null`.

Useful for a clean slate — wipes the database and the onboarding flag (the two Android switches usually need re-granting after this):

```bash
adb shell pm clear com.example.finman
```

## Project layout

```
app/src/main/java/com/example/finman/
├── FinmanApplication.kt            manual DI entry point
├── data/
│   ├── local/db/                   Room entities, DAO, converters, AppDatabase
│   ├── local/datastore/            regex rules and preferences
│   ├── model/                      ParsedTransaction, TransactionType, TransactionCategory
│   └── transactionrepository/      DB access boundary
├── di/AppContainer.kt              wires repository → use cases → view models
├── domain/
│   ├── parser/BankRegexRegistry.kt notification text → ParsedTransaction
│   └── usecase/                    save, delete, read, monthly summary, CSV export
├── presentation/
│   ├── home/                       HomeScreen, HomeViewModel, SummaryCard,
│   │                               TransactionItem, CategoryBreakdown
│   ├── overlay/                    OverlayActivity, FloatingInputDialog, OverlayLauncher
│   ├── theme/                      colour, type and shape system
│   └── format/Money.kt             INR formatting, month and day labels
└── service/TransactionNotificationListener.kt
```

## Data model

`TransactionEntity`: `amount`, `type` (`DEBIT` / `CREDIT`), `merchant?`, `note?`, `category`
(`FOOD`, `TRAVEL`, `BILLS`, `SHOPPING`, `TRANSFER`, `OTHER`), `sourcePackage`, `timestamp`, `createdAt`.

Month filtering is done in SQL with `strftime('%Y-%m', timestamp/1000, 'unixepoch')`; day filtering and the category breakdown are computed in the view model and screen respectively, so the DAO stays small.

## Regex rules

The default rule lives in two places on purpose — `BankRegexRegistry.AMOUNT_REGEX` and the DataStore default in `PreferencesKeys` — and `AmountRegexTest.bothCopiesOfRuleAreInSync` fails the build if they drift apart:

```
(?i)(?:\u20b9|Rs\.?|INR)[\s\u00A0]*([\d,]+(?:\.\d{1,2})?)
```

It matches `₹500`, `Rs 1,250.50`, `INR 500`, `Rs.12,34,567.89` and a `₹` followed by a non-breaking space; it deliberately ignores bare amounts like `500 debited`.

## Tests

```bash
./gradlew test
```

- `AmountRegexTest` — currency prefixes, grouping, NBSP, negative cases, and rule-sync guard.
- `CategorySpendTest` — grouping, ordering, percentage shares, credit exclusion, empty input.

## Known limitations

- Amounts are formatted as INR only; the parser is tuned to Indian bank phrasing.
- Deleting a transaction is immediate and has no undo.
- Category is suggested as `OTHER` on the sheet; there is no auto-categorisation by merchant yet.
- The CSV export covers one month at a time.
- There is no settings screen yet: the listener, regex rules and preferences are configured through the system and adb.
- Neither permission can be granted by an in-app dialog (Android has no runtime prompt for them). Finman deep-links to the right page; on builds where the overlay shortcut lands on the app list, the setup copy tells you to pick Finman from it.
- The release APK is signed with a local keystore that is not in the repo, so builds from a fresh clone are signed with the debug key and cannot update an installed release build.

## Roadmap

- Settings screen for regex rules and default categories.
- Manual entry for cash spending.
- Monthly budgets and per-category limits.
- Merchant → category auto-suggestion learned from past saves.
- Recurring-payment detection.

No license file yet — add one before publishing this repository.
