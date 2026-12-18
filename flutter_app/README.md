# StockFlow Companion (`stockflow_flutter`)

Standalone Flutter companion application for the **StockFlow** clothing inventory ecosystem (`applicationId = com.example.stockflow_flutter`).

## Features
- **Inventory Catalog:** Browse pre-seeded clothing SKUs, filter by category (`All`, `T-Shirts`, `Shirts`, `Hoodies`, `Pants`, `Jackets`, `Accessories`), search by name or SKU, and inspect stock status badges (`IN STOCK`, `LOW STOCK`, `OUT OF STOCK`).
- **Quick Stock In / Out:** Adjust SKU quantities directly and record timestamped `StockMovement` entries (`IN` / `OUT`).
- **Low-Stock Insights & Restock Queue:** Live KPI summary (total SKUs, total units, low-stock count, out-of-stock count, total EGP valuation) with filtered restock queue.
- **Persistent Local State:** Backed by `SharedPreferences` and reactive `ChangeNotifier` state (`provider`).
- **Android Integration:** Launched directly from the native StockFlow Android app via `SettingsActivity` (`packageManager.getLaunchIntentForPackage("com.example.stockflow_flutter")`).

## Running
```bash
cd flutter_app
flutter pub get
flutter test
flutter run
```
