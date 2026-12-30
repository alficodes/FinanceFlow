# Finance Flow

**Finance Flow** is an offline-first personal finance Android application built in Kotlin and Jetpack Compose. Record income and expenses, set monthly and per-category budgets, inspect visual spending trends, and convert between currencies locally—with zero accounts, zero tracking, and zero network calls.

---

## Download & Install (Android APK)

Want to install the app directly on your Android phone?

- **One-tap APK download:** [**Download `FinanceFlow-v1.0.0.apk`**](https://github.com/alficodes/FinanceFlow/releases/latest/download/FinanceFlow-v1.0.0.apk)
- **All releases:** Visit the [**Releases tab**](https://github.com/alficodes/FinanceFlow/releases)

For step-by-step phone installation tips, see [docs/INSTALL.md](docs/INSTALL.md).

---

## Key Features

### Dashboard & Monthly Trends
- Monthly **Total Income**, **Total Expenses**, and **Net Balance** summary cards calculated directly from stored entries.
- **Monthly Budget** status card (`On track`, `Near limit` at 80%+, or `Over budget`) with dynamic progress bar.
- **6-Month Trend Chart** with grouped Income/Expense bars and tap-to-inspect monthly totals.
- **Recent Transactions** list with category icons, notes, and quick tap-to-edit.

### Income & Expense Tracking
- Fast **Add / Edit Entry** flow with type toggle (`Expense` / `Income`), exact minor-unit input (`Long`), date picker (future dates blocked), custom or default categories, and notes (up to 200 characters).
- **Transactions** screen with `All` / `Income` / `Expenses` tabs, date-range / category / amount filters, active filter chips, sorting (`Newest`, `Oldest`, `Highest`, `Lowest`), grouped date headers, and swipe/long-press deletion with confirmation.

### Monthly & Category Budgets
- Set an overall monthly budget, individual category budgets, or both.
- Track remaining balance (`Limit − Expenses`), percentage used, and **Unbudgeted Spending**.
- **Copy budget from last month** (with overwrite confirmation when target limits already exist).
- Warns when a category budget exceeds the overall monthly budget.

### Category Summary
- Interactive **Donut Chart** + ranked breakdown list (by expense or income, for a specific month or all time).
- Tap any category row or slice to inspect its filtered records in **Transactions**.

### Multi-Currency Support & Offline Conversion
Supports **8 currencies** out of the box with Unicode BiDi isolation so Arabic symbols stay cleanly ordered:
- **INR** (`₹`), **USD** (`$`), **EUR** (`€`), **GBP** (`£`), **SAR** (`﷼`), **AED** (`د.إ`), **KD** (`د.ك`), **OMR** (`ر.ع.`)

Built-in currency tools:
1. **Settings → Convert currency:** Converts all stored transactions, monthly budgets, and category budgets atomically in Room using exact `BigDecimal` `HALF_UP` rounding and switches the ledger currency.
2. **Settings → Change currency:** Changes only the display unit/symbol while leaving stored numbers untouched.
3. **Per-Entry Currency Picker:** Enter an income, expense, or budget limit in any of the 8 currencies—Finance Flow converts and saves it into your active ledger currency (so totals, budgets, and charts remain consistent) while preserving original-entry metadata (`Entered as ...`).
4. **3-Decimal International FX Quotes:** Exchange rates are capped at **3 decimal places** using the stronger-currency-base convention (`1 stronger = rate weaker`), preventing rounding distortion on high-ratio pairs such as `INR ↔ KD` or `INR ↔ OMR`. Built-in reference rates can be edited before saving or converting.

### Editorial Design & Smooth Experience
- **Light (`#F6F1E7` parchment) & Dark (`#171411` walnut)** editorial themes with warm paper surfaces, hairline borders, and brass (`#8A5A12` / `#E5B869`) accents.
- Bundled **Newsreader**, **IBM Plex Sans**, and **IBM Plex Mono** typography for crisp offline rendering.
- Zero-flash startup splash screen synced with the in-app theme (`System` / `Light` / `Dark`) via synchronous preferences caching and Android 12+ `UiModeManager`.

---

## Tech Stack & Architecture

- **Language:** Kotlin `2.2.10`
- **UI:** Jetpack Compose (BOM `2026.02.01`), Material 3, Navigation Compose `2.10.2`
- **Architecture:** MVVM + Repository + `StateFlow`, manual DI (`AppContainer`)
- **Database:** Room `2.8.5` (v1 → v2 migration, schema JSON exported in [app/schemas/](app/schemas/))
- **Preferences:** Jetpack DataStore `1.3.0` + synchronous cold-start cache
- **Precision:** All monetary values stored as `Long` minor units and converted with `BigDecimal` (zero floating-point money math)
- **Permissions:** None (completely offline, no `INTERNET` permission)
- **Android SDK:** `minSdk = 24` (Android 7.0+), `targetSdk = 35`, `compileSdk = 37`

## Project Layout

```text
app/src/main/java/com/financeflow/app/
├── data/
│   ├── dao/          # Room DAOs for transactions, categories, and budgets
│   ├── database/     # FinanceFlowDatabase (v2 + MIGRATION_1_2) & default categories
│   ├── datastore/    # SettingsRepository (DataStore + sync theme/currency cache)
│   ├── entity/       # Room entities and relations
│   ├── model/        # Currency, ThemeMode, SortOrder, DateRange enums
│   └── repository/   # Single source of truth & atomic currency conversion
├── ui/
│   ├── components/   # Paper cards, pills, charts, CurrencySelector, TopBar, BottomBar
│   ├── navigation/   # Navigation Compose routes & transitions
│   ├── screens/      # Dashboard, Transactions, Add/Edit Entry, Budgets, Summary, Settings
│   └── theme/        # Color tokens, Newsreader/IBM Plex typography, animated theme
├── util/             # MoneyUtils, CurrencyConverter, DateUtils, FinanceCalculator
└── viewmodel/        # StateFlow ViewModels & factory
```

## Build & Run Tests

```powershell
# Build debug APK
.\gradlew.bat :app:assembleDebug

# Run unit tests (28 tests)
.\gradlew.bat :app:testDebugUnitTest
```

Generated debug APK path: `app/build/outputs/apk/debug/app-debug.apk`
