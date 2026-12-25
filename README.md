# SRK DevOps Team — Placement Tracker

Native Android (**Kotlin + Jetpack Compose**) mobile application with a real-time **Node.js (Express + WebSockets + JWT + bcrypt)** backend and **MySQL 8** database.

## Architecture
- **Android App (`app/`)**: Jetpack Compose Material 3 UI, JWT stored via Android Keystore (`EncryptedSharedPreferences`), OkHttp REST & WebSocket live sync, Role-Based Access Control (Admin & Coordinator).
- **Backend (`backend/`)**: Express REST API, Zod input validation, bcrypt password hashing, HS256 JWT authentication, rate limiting, Helmet security headers, and team-scoped WebSocket broadcasts.
- **Database (`database/init.sql`, `docker-compose.yml`)**: MySQL 8 with separate `admins` and `coordinators` tables connected via `FOREIGN KEY (admin_id) REFERENCES admins(id)`, plus `students`, `company_calls`, `interviews`, `hr_contacts`, and `chat_messages`.

## Quick Start
1. Copy `backend/.env.example` to `backend/.env` and set a strong `JWT_SECRET` and DB password.
2. Start MySQL:
   ```bash
   docker compose up -d
   ```
3. Start the backend API:
   ```bash
   cd backend
   npm install
   npm start
   ```
4. Build & run the Android app:
   ```bash
   ./gradlew :app:assembleDebug
   ```
