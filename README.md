# StockFlow — Smart Clothing Inventory Management (Phase 2)

Native Android clothing inventory app (**Kotlin**, **Jetpack Compose + XML ViewBinding**, **Room v3**, **Coroutines/Flow**, **WorkManager**, **Gemini AI Agentic Assistant**) paired with a standalone **Flutter Companion App** (`flutter_app/`).

---

## Architecture & Phase 2 Features (Tasks 1–6)

1. **Task 1 — Validation & Security (`Validators.kt`, `PasswordHasher.kt`):**
   - Pure-Kotlin validation rules for email, password, product name, SKU format (`A-Z0-9_-`), color, quantity, price, and stock adjustment bounds.
   - Salted PBKDF2-HMAC-SHA256 (`10,000` iterations) password hashing with constant-time verification (`MessageDigest.isEqual`) and transparent legacy plaintext upgrade on login.
2. **Task 2 — Agentic AI Support (`com.example.stockflow.agent`):**
   - `StockAgentTools` registers seven structured functions: `list_products`, `add_product`, `adjust_stock`, `update_price`, `toggle_favorite`, `delete_product`, and `get_inventory_summary`.
   - `GeminiClient` (OkHttp + Gson against Gemini `generateContent`), `LlmClient` interface, `ToolExecutor` executing against repositories and raising low-stock callbacks, and `AgentOrchestrator` running a bounded multi-step tool loop with explicit user confirmation (`PendingAction`) before destructive deletions (`delete_product`).
3. **Task 3 — Room Schema v3 & Repository DI (`Entities.kt`, `AppDatabase.kt`, `Repositories.kt`, `RoomRepositories.kt`, `InventoryViewModel.kt`):**
   - Added `StockMovement` entity with `FOREIGN KEY ... ON DELETE CASCADE` and indexed `productId`/`sku`, plus `AppDatabase.MIGRATION_2_3` preserving existing v2 product rows.
   - Extracted `ProductRepository`, `StockMovementRepository`, and `UserRepository` interfaces and injected them into `InventoryViewModel` (with `InventoryViewModel.Factory`).
4. **Task 4 — WorkManager Alerts, Audit Trail, Analytics & External App Launch:**
   - `RestockWorker` and `RestockScheduler` scan Room inventory off the UI thread and post low-stock / out-of-stock notifications (`POST_NOTIFICATIONS`).
   - `ProductDetailsActivity` logs every Stock In / Stock Out to `StockMovement` and displays recent movement history.
   - `SettingsActivity` connects directly to `ChatActivity`, schedules manual restock alerts, and launches the external Flutter companion package (`com.example.stockflow_flutter`).
5. **Task 5 — Jetpack Compose AI Assistant UI (`ChatViewModel.kt`, `ChatActivity.kt`):**
   - Material 3 Compose chat timeline wired to `nav_ai` across bottom navigation (`bottom_nav_menu.xml`), displaying starter prompts, loading state, inline confirmation dialogs for `delete_product`, and `ChatUiState` management.
6. **Task 6 — Automated Tests & Documentation:**
   - **JVM Unit Tests (`app/src/test`):** 25 JUnit 4 + Mockito-Kotlin tests across 8 test classes (`ValidatorsTest`, `PasswordHasherTest`, `InventoryLogicTest`, `InventoryViewModelTest`, `ChatViewModelTest`, `ToolExecutorTest`, `AgentOrchestratorTest`, `GeminiClientTest`).
   - **Instrumented Tests (`app/src/androidTest`):** Room migration & CASCADE tests (`DatabaseTest`) and Espresso UI tests (`StockFlowEspressoTest`).
   - **Docs:** `docs/PAPER_REVISIONS.md`, `docs/StockFlow_ACM_Phase2.tex`, `docs/DEMO_SCRIPT_AND_QA.md`.

---

## Standalone Flutter Companion App (`flutter_app/`)

Located outside the native Android Gradle build inside `flutter_app/` (`applicationId = com.example.stockflow_flutter`):
- Features clothing catalog browsing, category filtering, search, SKU creation, Stock In / Stock Out tracking with a live movement ledger, low-stock restock priority queue, and `SharedPreferences` persistence via `provider` (`InventoryController`).
- Launched from StockFlow Android via `SettingsActivity -> Open Flutter companion app`.

---

## Setup & Commands

1. Add your Gemini API key (never committed to Git) to `local.properties`:
   ```properties
   sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
   GEMINI_API_KEY=your_gemini_api_key_here
   ```
2. Run JVM unit tests (JUnit 4 + Mockito):
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
3. Build Android app & instrumentation test APKs:
   ```powershell
   .\gradlew.bat assembleDebug assembleDebugAndroidTest
   ```
4. Run Flutter companion tests (in `flutter_app/`):
   ```bash
   cd flutter_app && flutter pub get && flutter test
   ```
