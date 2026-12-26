# EduIntern — University Internship Management System & LMS

A full-stack **Java (Spring Boot 3.4) + React (TypeScript + Vite + Tailwind CSS)** platform designed for Indian universities, affiliated colleges, coordinators, and students to manage the complete structured internship lifecycle.

> **Transparency & Compliance**: EduIntern clearly distinguishes platform-provided structured training from formal university approval, academic credit allocation, or UGC recognition. Institution-specific disclaimers are configurable per university.

## Project Structure

```text
eduintern-java-react/
├── backend/                          # Java 17 + Spring Boot 3.4.2 (Maven)
│   ├── src/main/java/in/eduintern/
│   │   ├── config/                   # SecurityConfig (JWT, CORS, Headers), DataSeeder
│   │   ├── controller/               # REST API controllers (Auth, Academic, Payment, Assessment, Attendance/Assignment, Documents/Certificates, Admin)
│   │   ├── exception/                # GlobalExceptionHandler & ApiException
│   │   ├── model/                    # Indexed JPA entities & enums
│   │   ├── repository/               # Spring Data JPA repositories
│   │   ├── security/                 # JwtService, JwtAuthenticationFilter, RateLimitAndLoggingFilter, CurrentUserService
│   │   └── service/                  # AuthService, PaymentService, CertificateService, PdfService, FileStorageService, BulkUploadExportService, DtoMapper, ActivityLogService
│   ├── src/main/resources/           # application.properties (H2 dev) & application-prod.properties (PostgreSQL)
│   ├── src/test/java/in/eduintern/   # Integration tests covering RBAC, HMAC payments, answer hiding, PDF & verification
│   ├── .env.example
│   └── pom.xml
├── frontend/                         # React 18 + TypeScript + Vite + Tailwind CSS
│   ├── src/
│   │   ├── api/                      # Axios client with Bearer + HTTP-only cookie support & blob downloads
│   │   ├── components/               # Navbar, Footer, ProtectedRoute, UI primitives (Modal, StatCard, StatusBadge, ConfirmDialog)
│   │   ├── context/                  # AuthContext, ToastContext
│   │   ├── i18n/                     # Natural English / Hindi bilingual dictionary & Context
│   │   ├── pages/                    # LandingPage, CourseDetailPage, VerifyCertificatePage, LoginPage, RegisterPage, StudentDashboard, CoordinatorDashboard, AdminDashboard
│   │   └── types/                    # TypeScript interfaces
│   ├── .env.example
│   └── package.json
├── docs/
│   ├── API.md                        # Complete REST API reference
│   └── DEPLOYMENT_AND_COMPLIANCE.md  # Production Razorpay, S3, PostgreSQL & DPDP/UGC compliance guide
└── README.md
```

## Key Features

- **Bilingual UI (English / हिन्दी)** persisted across refreshes across navigation, landing page, courses, auth, registration, FAQs, and dashboards.
- **Role-Based Portals (Strict RBAC + Ownership Checks)**:
  - **Student**: 6-step registration wizard, mock HMAC-verified checkout + PDF receipt, live classes & recordings, attendance tracking, assignment uploads with feedback, timed MCQ assessment (**correct answers never exposed before submission**), consent letter, acceptance letter, report guide, marksheet, and QR-verified landscape PDF certificate.
  - **College Coordinator**: College-scoped analytics, searchable student table, **CSV/XLSX bulk upload** with column validation/deduplication/row-level errors, **Excel export**, student profile viewer, and assignment grading.
  - **Super Admin**: System-wide KPIs & Recharts analytics, CRUD for universities, colleges, coordinators, courses, certificate revocation, payments, and recent activity feed.
- **Public Certificate Verification**: `/verify` and `/verify/:certificateId` with QR code linking from generated PDF certificates.
- **Security**: BCrypt (cost 12), stateless JWT + HTTP-only SameSite cookies, rate limiting, security headers, strict file extension/size allowlist, path-traversal protection, and constant-time HMAC-SHA256 payment signature verification.

## Quick Start (Local Development)

### Prerequisites
- **Java 17+**
- **Maven 3.9+**
- **Node.js 20+** and **npm 10+**
- No external database needed for local dev (uses zero-config file-based H2 in `./backend/data/eduintern`; switch to PostgreSQL via `SPRING_PROFILES_ACTIVE=prod`).

### 1. Start the Backend (Port 8080)
```bash
cd backend
mvn spring-boot:run
```
(Uses port `8080` by default to avoid macOS AirPlay Receiver on port `5000`. Override anytime with `PORT=5050 mvn spring-boot:run`.)
On first boot, `DataSeeder` automatically populates sample universities, colleges, 6 bilingual internship courses, batches, materials, assignments, MCQ assessments, demo accounts, and a sample verifiable certificate (`EDU-2026-DEMO0001`).

Run backend integration tests:
```bash
cd backend
mvn test
```

### 2. Start the Frontend (Port 4200)
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:4200`. Vite proxies `/api` requests directly to `http://localhost:8080`.

### Build for Production
```bash
cd backend && mvn clean package -DskipTests
cd frontend && npm run build
```

## Demo Credentials (Development Mode Only)

| Role | Email | Password | Notes |
|---|---|---|---|
| **Super Admin** | `admin@eduintern.in` | `Admin@1234` | Full system management & analytics |
| **College Coordinator** | `coordinator@visc.edu.in` | `Coord@1234` | VISC college scope, bulk upload, Excel export |
| **College Coordinator** | `coordinator@adc.edu.in` | `Coord@1234` | Agrasen Degree College scope |
| **Student (Completed)** | `aarav.student@visc.edu.in` | `Student@1234` | Certificate ID: `EDU-2026-DEMO0001` |
| **Student (Exam Ready)** | `priya.student@visc.edu.in` | `Student@1234` | Paid & 100% attendance — ready for MCQ |
| **Student (Pending Fee)** | `rohan.student@visc.edu.in` | `Student@1234` | Try mock HMAC checkout & PDF receipt |

## Documentation
- [API Reference](docs/API.md)
- [Deployment, Live Razorpay, Cloud Storage & Compliance](docs/DEPLOYMENT_AND_COMPLIANCE.md)
