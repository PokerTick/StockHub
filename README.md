# StockHub

**StockHub** is a mobile-first warehouse and business management application designed for Indonesian Micro, Small, and Medium Enterprises (UMKM). It helps business owners and staff prevent overstocking and product spoilage by combining batch-level **FIFO/FEFO inventory tracking**, **automated sales-to-finance recording**, **restock forecasting**, and a **guided UMKM learning curriculum** in one Android app.

---

## Key Features

- **Onboarding & Role-Based Access (RBAC):** Phone (`+62`)/email and optional Google Sign-In authentication with separate **Owner** (full access) and **Staff** (sales & stock operations) roles, plus UU PDP consent tracking.
- **Inventory & FIFO/FEFO Expiry Tracking:** Manage products with live unit margin calculation, low-stock alerts, and batch expiration dates with automated First-Expired-First-Out / First-In-First-Out stock deduction on sales.
- **Finance Manager:** Track daily, weekly, and monthly income, expenses, and gross profit, with sales automatically recorded to the financial ledger.
- **Analytics & Restock Forecasting:** Visualize sales trends and top-selling products, with moving-average demand estimates to warn when stock is running low.
- **UMKM Guide & Knowledge Modules:** Step-by-step business milestones (legality, NIB/NPWP, operations, marketing) and bite-sized educational articles readable offline.
- **Alerts & CSV Export:** Background low-stock and near-expiry notifications, plus one-tap CSV export for inventory and transactions.

---

## SDG Alignment

- **SDG 12 — Responsible Consumption and Production:** Reduces food and physical goods waste via batch expiry tracking, FIFO/FEFO deduction, and demand forecasting.
- **SDG 8 — Decent Work and Economic Growth:** Supports UMKM formalization, financial literacy, and margin visibility.

---

## Architecture & Tech Stack

StockHub follows a **3-tier client-server architecture**:

- **Android Client:** Kotlin (XML Views + ViewBinding + Material 3), ViewModel/StateFlow, Retrofit + OkHttp, Room (offline cache), Jetpack DataStore, and WorkManager.
- **Backend API:** NestJS (TypeScript) deployed on Vercel Serverless Functions with JWT & role-based guards.
- **Database & Storage:** Supabase (PostgreSQL, Auth, and Storage).

---

## Running the Android App

1. Open the `StockHub` folder in **Android Studio** (Minimum SDK 26 / Android 8.0).
2. Select an Android emulator or physical device and click **Run**, or install from the terminal:
   ```powershell
   .\gradlew installDebug
   ```

