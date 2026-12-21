# StockFlow Phase 2 — Demo Script & Oral Defense Q&A Cheat Sheet

## Live Demo Flow (3–4 Minutes)

1. **Login / Registration & Security (`MainActivity.kt`, `PasswordHasher.kt`, `Validators.kt`):**
   - Open StockFlow -> switch to *Create New Account* -> show invalid email/password validation (`Validators`).
   - Register a new manager account -> stored in Room with salted PBKDF2-HMAC-SHA256 (`PasswordHasher`).
   - Sign in -> persists login in `SessionManager` (`SharedPreferences`) and navigates to `HomeActivity`.
2. **Inventory Overview & Stock Movements (`HomeActivity.kt`, `ProductDetailsActivity.kt`):**
   - Filter clothing SKUs by category chips (`T-Shirts`, `Hoodies`, etc.) or search by SKU.
   - Tap a product -> tap **+ Stock In** or **- Stock Out** -> show live quantity update and **Recent Stock Movements** card powered by `StockMovement` entity + `RoomStockMovementRepository`.
   - Note that Stock Out cannot drive quantity below `0` (`InventoryLogic.canStockOut`) and dropping to `<= 5` enqueues a WorkManager low-stock notification check (`RestockScheduler`).
3. **Agentic AI Assistant (`ChatActivity.kt`, `ChatViewModel.kt`, `AgentOrchestrator.kt`, `ToolExecutor.kt`):**
   - Tap **AI** in the bottom navigation bar.
   - Ask: *"Show low stock products and add 5 units to TS-003"*. Explain how `GeminiClient` returns a `functionCall` (`list_products` / `adjust_stock`), `ToolExecutor` executes against `ProductRepository` & `StockMovementRepository`, and `AgentOrchestrator` feeds the result back to Gemini.
   - Ask: *"Delete product TS-003"*. Show the **Confirmation Required** card (`PendingAction`, `requiresConfirmation = true`) before any destructive deletion runs.
4. **Low-Stock WorkManager Check & Flutter Companion (`SettingsActivity.kt`, `flutter_app/`):**
   - Open **Settings** -> show live `InventoryViewModel.stats`.
   - Tap **Run low-stock notification check** (`POST_NOTIFICATIONS` permission check -> `RestockScheduler.scheduleCheck`).
   - Tap **Open Flutter companion app** -> launches `com.example.stockflow_flutter` via `packageManager.getLaunchIntentForPackage` (or shows Toast fallback if not installed).
   - Switch to the **StockFlow Companion** Flutter app (`flutter_app/`) showing clothing catalog filtering, quick Stock In/Out, and the Restock & Ledger Insights tab.

---

## Rapid Oral Defense Q&A

1. **How did Phase 2 evolve StockFlow's architecture compared to Phase 1?**
   - Phase 1 called `AppDao` directly from Activities (`StockFlow_ACM_Abstract.pdf` Section 6). Phase 2 introduces `ProductRepository`, `StockMovementRepository`, and `UserRepository` interfaces (`Repositories.kt` + `RoomRepositories.kt`), `InventoryViewModel` with constructor dependency injection, and Room schema v3 (`MIGRATION_2_3` adding `stock_movements`).
2. **Why is the AI assistant "agentic" rather than plain chat?**
   - `StockAgentTools` registers seven structured function schemas (`list_products`, `add_product`, `adjust_stock`, `update_price`, `toggle_favorite`, `delete_product`, `get_inventory_summary`). `AgentOrchestrator` runs a bounded multi-step tool loop (`maxSteps`) where `ToolExecutor` reads/mutates real Room repositories and pauses for explicit user approval on `delete_product`.
3. **How do you guarantee legacy Phase 1 users don't lose access after adding PBKDF2 hashing?**
   - `PasswordHasher.verify` detects whether the stored password starts with `pbkdf2:`; legacy plaintext passwords still verify via constant-time `MessageDigest.isEqual` and are transparently re-hashed (`userRepo.updateUser`) on next login.
4. **How is Room database schema evolution tested?**
   - `DatabaseTest.migration2To3_createsStockMovementsTablePreservingProducts` creates a real v2 SQLite file using `FrameworkSQLiteOpenHelperFactory`, seeds a product row, runs `AppDatabase.MIGRATION_2_3`, and verifies existing rows survive alongside the new `stock_movements` table.
5. **Where does Flutter fit without rewriting the native Android app?**
   - `flutter_app/` is a standalone companion project (`com.example.stockflow_flutter`) using `provider` (`InventoryController`) and `SharedPreferences` (`InventoryStorage`), connected cleanly via an Android package launcher Intent from `SettingsActivity`.
