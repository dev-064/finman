# High-Level Design (HLD)
## Offline-First Android finman — MVP

---

### 1. Product Vision
A **100% offline** Android app that automatically captures UPI/bank transaction notifications, shows an instant floating input card for categorization, and maintains a local transaction ledger with monthly summaries and CSV export. No cloud, no accounts, no analytics.

---

### 2. System Context

```
┌─────────────────────────────────────────────────────────────────┐
│                        ANDROID DEVICE                            │
│  ┌──────────────────┐    ┌──────────────────────────────────┐  │
│  │  Banking/UPI     │───▶│  NotificationListenerService       │  │
│  │  Apps (GPay,     │    │  (Background, System-bound)        │  │
│  │  PhonePe, etc.)  │    │  • Filters by package whitelist    │  │
│  └──────────────────┘    │  • Regex extracts amount/type/merchant│  │
│                          │  • Triggers Floating Input Card      │  │
│                          └──────────────┬─────────────────────┘  │
│                                         │                        │
│                    ┌────────────────────┼────────────────────┐  │
│                    ▼                    ▼                    ▼  │
│         ┌─────────────────┐  ┌─────────────────┐  ┌──────────┐ │
│         │  Room Database  │  │  DataStore      │  │  CSV     │ │
│         │  (Transactions) │  │  (Preferences)  │  │  Export  │ │
│         └────────┬────────┘  └────────┬────────┘  └────┬─────┘ │
│                  │                    │                │       │
│                  ▼                    ▼                ▼       │
│         ┌──────────────────────────────────────────────────┐   │
│         │              Jetpack Compose UI                   │   │
│         │  • Onboarding (permissions + app picker)          │   │
│         │  • Home Screen (list + totals + actions)          │   │
│         │  • Floating Input Card (overlay)                  │   │
│         │  • Manual Entry Dialog                            │   │
│         │  • Settings / Export                              │   │
│         └──────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
```

---

### 3. Core Components & Responsibilities

| Component | Technology | Responsibility |
|-----------|------------|----------------|
|| **Notification Capture** | `NotificationListenerService` | Intercept all SMS/bank notifications; parse via regex; emit `ParsedTransaction` ||
| **Floating Input Card** | `SYSTEM_ALERT_WINDOW` + Compose `Dialog` (API 34+) or Transparent Activity | Show pre-filled modal over any app; collect note/category; persist or dismiss |
| **Local Persistence** | Room (SQLite) + Kotlin Flow | Store transactions; reactive query for home screen; CRUD + monthly aggregation |
| **Preferences** | Jetpack DataStore (Preferences) | Persist custom category list; user settings |
| **UI Layer** | Jetpack Compose (Material 3) | All screens: onboarding, home, manual entry, settings, export |
| **Export** | FileProvider + `Intent.ACTION_SEND` | Generate CSV in `cacheDir`; share via system sheet |

---

### 4. Data Flow — Core Loop

```
Notification Arrives
       │
       ▼
┌──────────────────┐
│ Notification     │
│ Listener Service │
│ (onNotification  │
│  Posted)         │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ Filter by pkg    │ ──────── No ───────▶ │ Drop (privacy)   │
│ name (DataStore) │                       └──────────────────┘
└────────┬─────────┘
         │ Yes
         ▼
┌──────────────────┐
│ Check            │
│ FLAG_GROUP_      │
│ SUMMARY          │
└────────┬─────────┘
         │
         ▼ (not summary)
┌──────────────────┐
│ Get EXTRA_BIG_   │
│ TEXT (fallback   │
│ EXTRA_TEXT)      │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ Regex Engine     │
│ (per-package     │
│ patterns)        │
└────────┬─────────┘
         │
         ▼
   ┌─────────┐
   │ Parsed? │── No ──▶ Drop (non-transaction: OTP, promo)
   └────┬────┘
        │ Yes
        ▼
┌──────────────────┐
│ Create           │
│ ParsedTransaction│
│ (amount, type,   │
│ merchant, pkg,   │
│ timestamp)       │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐     User saves     ┌──────────────────┐
│ Show Floating    │ ────────────────▶  │ Room INSERT      │
│ Input Card       │                     │ (via Repository) │
│ (pre-filled)     │                     └────────┬─────────┘
└────────┬─────────┘                              │
         │                                        ▼
         │                              ┌──────────────────┐
         │ Dismissed (OTP/promo)        │ Flow emits new   │
         └────────────────────────────▶ │ list → UI updates│
                                        └──────────────────┘
```

---

### 5. Key Technical Decisions & Rationale

| Decision | Rationale |
|----------|-----------|
| **Single-module MVVM** | MVP scope is small; avoids multi-module overhead; easy to split later |
| **NotificationListenerService** | Only Android API that reads notifications in real-time without `READ_SMS` (deprecated/restricted) |
| **Regex per package** | Bank notification formats vary wildly; maintainable via DataStore-configurable patterns |
| **Compose Dialog from Service (API 34+)** | New `DialogProperties.windowType = TYPE_APPLICATION_OVERLAY` eliminates manual `WindowManager` boilerplate |
| **Foreground Service for overlay** | Required on Android 14+ (API 34) for `TYPE_APPLICATION_OVERLAY` from background |
| **Room + Flow** | Compile-time SQL safety; reactive UI with zero boilerplate; `collectAsStateWithLifecycle` |
| **DataStore Preferences** | Async, transactional, coroutine-native; replaces `SharedPreferences` |
| **CSV via FileProvider** | Secure file sharing without `WRITE_EXTERNAL_STORAGE`; works on Android 10+ |
| **No DI framework (Hilt/Koin)** | MVP scale; manual constructor injection in `Application` class is sufficient |

---

### 6. Permissions Required

| Permission | Type | Purpose |
|------------|------|---------|
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Manifest (system) | Allow `NotificationListenerService` to receive notifications |
| `SYSTEM_ALERT_WINDOW` | Runtime (special) | Draw floating input card over other apps |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Manifest + Runtime | Run overlay service on Android 14+ |
| `POST_NOTIFICATIONS` | Runtime (Android 13+) | Show foreground service notification |

---

### 7. Non-Functional Requirements

| Attribute | Target |
|-----------|--------|
| **Offline-first** | 100% functional without network |
| **Parse latency** | < 50 ms per notification (main thread!) |
| **Overlay show time** | < 200 ms from notification to card visible |
| **DB write latency** | < 10 ms (Room + IO dispatcher) |
| **App size** | < 5 MB (no heavy deps) |
| **Min SDK** | 24 (Android 7.0) — covers 95%+ devices |
| **Target SDK** | 35 (Android 15) |

---

### 8. Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Bank changes notification format | High | Parse fails silently | Per-package regex in DataStore; in-app "test notification" screen; fallback to manual entry |
| `SYSTEM_ALERT_WINDOW` denied | Medium | Overlay never shows | Clear onboarding rationale; fallback to transparent Activity (always works) |
| `NotificationListenerService` killed | Low | Missed transactions | Foreground service with persistent notification; `START_STICKY` |
| Regex false positives (OTP as amount) | Medium | Junk entries | Negative keyword filter (failed, OTP, verification, promo); user dismisses |
| Android 14+ foreground service restrictions | High | Overlay blocked | `FOREGROUND_SERVICE_SPECIAL_USE` + proper notification channel; test on API 34+ |

---

### 9. Out of Scope (MVP)
- Cloud sync / backup
- Multi-device support
- Charts / analytics / budgets
- Bank account linking (OAuth, aggregators)
- Recurring transaction detection
- Multi-currency
- OCR / receipt scanning
- Widgets / quick settings tile
- Biometric lock

---

### 10. Milestones

| Phase | Deliverable |
|-------|-------------|
| **M1: Foundation** | Project setup, Gradle, Room entity/DAO/DB, DataStore keys, Application class |
| **M2: Notification Core** | `NotificationListenerService` with whitelist filter, regex engine, parsed transaction model |
| **M3: Floating Overlay** | Foreground service + Compose Dialog (`TYPE_APPLICATION_OVERLAY`), permission flow |
| **M4: UI — Onboarding & Home** | Permission screens, app picker (DataStore), home screen (list + totals), manual entry |
| **M5: Export & Polish** | CSV export via FileProvider, settings, category management, testing on API 24–35 |