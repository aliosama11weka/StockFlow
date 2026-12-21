# StockFlow Phase 2 Paper Revisions (`StockFlow_ACM_Abstract.pdf` -> `StockFlow_ACM_Phase2.tex`)

This document tracks every change applied to upgrade Team 61's Phase 1 ACM abstract (`StockFlow_ACM_Abstract.pdf`) into the Phase 2 submission paper (`docs/StockFlow_ACM_Phase2.tex`):

1. **Preserved Team 61 Metadata & Origin:**
   - Kept all seven Team 61 authors, student IDs, tracks (`IS` / `CSYS`), email addresses, course identifier (`FNI 421 Mobile Computing`), and public repository URL (`https://github.com/aliosama11weka/StockFlow`).
2. **Upgraded Architecture & Security Narrative (Task 1 & Task 3):**
   - Updated Section 3 and Section 5 from direct Activity-to-`AppDao` access (Phase 1 Figure 1) to MVVM + Repository Dependency Injection (`InventoryViewModel`, `ProductRepository`, `StockMovementRepository`, `UserRepository`, and Room implementations).
   - Documented pure-Kotlin validation (`Validators`) and salted PBKDF2-HMAC-SHA256 authentication (`PasswordHasher`) with transparent upgrade of legacy plaintext user records.
   - Expanded Room schema documentation from **version 2** (2 tables: `products`, `users`) to **version 3** (3 tables: `products`, `users`, `stock_movements`, plus `MIGRATION_2_3`).
3. **Documented Phase 2 Features (Task 2, Task 4, Task 5 & Flutter):**
   - Added **WorkManager** low-stock notifications (`RestockWorker`, `RestockScheduler`, `POST_NOTIFICATIONS`) and persistent `StockMovement` audit trails on `ProductDetailsActivity`.
   - Added the **Agentic AI Inventory Assistant** (`com.example.stockflow.agent`: `StockAgentTools`, `LlmClient`, `GeminiClient`, `ToolExecutor`, `AgentOrchestrator`, `ChatViewModel`, `ChatActivity`) supporting seven real inventory tools and mandatory confirmation before destructive deletion (`delete_product`).
   - Added the **Standalone Flutter Companion App** (`flutter_app/`, `applicationId = com.example.stockflow_flutter`) with external Activity launcher integration from `SettingsActivity`.
4. **Updated Verification & Quality Section (Task 6):**
   - Replaced the Phase 1 future-work note with implemented verification across JUnit 4 + Mockito-Kotlin JVM unit tests and AndroidX Room + Espresso instrumentation tests.
