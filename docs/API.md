# EduIntern — REST API Documentation

Base URL (local dev): `http://localhost:8080/api`

Authentication supports **both** an HTTP-only cookie (`eduintern_token`, set automatically on login/register) and the `Authorization: Bearer <jwt>` header.

---

## Health & Support
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/health` | Public | Server health, dev mode flag, active payment provider |
| POST | `/api/support/inquiry` | Public | Submit contact/support inquiry |

## Authentication (`/api/auth`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a student with university, college, academic info & optional `courseId` |
| POST | `/api/auth/login-student` | Public | Student password login (`identifier`, `password`) |
| POST | `/api/auth/login-coordinator` | Public | College Coordinator login |
| POST | `/api/auth/login-admin` | Public | Super Admin login |
| POST | `/api/auth/request-otp` | Public | Issue 6-digit OTP (`purpose`: `LOGIN` or `RESET_PASSWORD`). Dev mode logs OTP and returns `devOtpHint` |
| POST | `/api/auth/verify-otp-login` | Public | Verify OTP and create session |
| POST | `/api/auth/reset-password` | Public | Reset password using verified OTP |
| GET | `/api/auth/me` | Authenticated | Current logged-in user profile |
| POST | `/api/auth/logout` | Public | Clear HTTP-only auth cookie |

## Universities & Colleges
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/universities` | Public | List active universities |
| POST | `/api/universities` | SUPER_ADMIN | Create university |
| PUT | `/api/universities/:id` | SUPER_ADMIN | Update university & compliance disclaimers |
| DELETE | `/api/universities/:id` | SUPER_ADMIN | Soft-deactivate university |
| GET | `/api/colleges` | Public | List colleges (optional `?universityId=`) |
| POST | `/api/colleges` | SUPER_ADMIN | Create college linked to university |
| PUT | `/api/colleges/:id` | SUPER_ADMIN | Update college |

## Courses, Materials & Batches
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/courses` | Public | Search/filter/paginate courses (`category`, `search`, `page`, `size`) |
| GET | `/api/courses/:idOrSlug` | Public | Course details, syllabus, batches & public material summary |
| POST | `/api/courses` | SUPER_ADMIN | Create internship course |
| PUT | `/api/courses/:id` | SUPER_ADMIN | Update internship course |
| GET | `/api/courses/:id/materials` | Authenticated | Materials list (protected URLs unlocked after payment) |
| POST | `/api/courses/:id/materials` | SUPER_ADMIN | Add material/live class/recording (multipart file or URL) |
| GET | `/api/courses/:id/materials/:materialId/download` | Paid Student / Admin | Download material file |
| GET | `/api/courses/:id/batches` | Public | List course batches |
| POST | `/api/courses/:id/batches` | SUPER_ADMIN | Create batch |
| POST | `/api/enrollments` | STUDENT | Select/enroll in a course |
| GET | `/api/enrollments/my` | Authenticated | Current student enrollments |

## Payments (`/api/payments`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/payments/create-order` | Authenticated | Create payment order (`MOCK` or `RAZORPAY`) |
| POST | `/api/payments/verify` | Authenticated | Verify `HMAC-SHA256(orderId + "|" + paymentId, secret)` and activate enrollment |
| GET | `/api/payments/history` | Role-scoped | Payment history (student=own, coordinator=college, admin=all) |
| GET | `/api/payments/:id/receipt` | Owner / Coord / Admin | Download PDF payment receipt |

## Assessments (`/api/assessments`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/assessments/:courseId` | Authenticated | Fetch MCQ questions (**correct answers NEVER exposed to students**) |
| POST | `/api/assessments/:courseId/submit` | STUDENT | Server-side grading; enforces duplicate submission block & auto-issues certificate if eligible |
| GET | `/api/assessments/:courseId/results` | Owner / Coord / Admin | Post-submission score & pass/fail |
| POST | `/api/assessments/:courseId` | SUPER_ADMIN | Create/replace course assessment and questions |

## Attendance & Assignments
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/attendance/student/:studentId` | Owner / Coord / Admin | Student attendance % and session log |
| POST | `/api/attendance/mark` | Owner / Coord / Admin | Record attendance & re-check certificate eligibility |
| GET | `/api/attendance/course/:courseId` | Coord / Admin | Course attendance records |
| GET | `/api/assignments/:courseId` | Authenticated | Course assignments (includes student's submission) |
| POST | `/api/assignments/:courseId` | SUPER_ADMIN | Create assignment |
| POST | `/api/assignments/submit` | STUDENT | Multipart file + text submission |
| GET | `/api/assignments/student/:studentId` | Owner / Coord / Admin | Student assignment submissions |
| GET | `/api/assignments/submissions/manage` | Coord / Admin | Reviewable submissions list |
| PUT | `/api/assignments/submissions/:submissionId/grade` | Coord / Admin | Grade submission with marks & feedback |
| GET | `/api/assignments/submissions/:submissionId/file` | Owner / Coord / Admin | Download submitted file |

## Documents & Certificates
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/certificates/verify/:certificateId` | **Public** | Public authenticity verification |
| GET | `/api/certificates/:courseId/eligibility` | Owner / Coord / Admin | Detailed completion checklist |
| GET | `/api/certificates/:courseId/download` | Owner / Coord / Admin | Landscape PDF certificate with ZXing QR code (only when eligible) |
| GET | `/api/documents/:courseId/marksheet` | Owner / Coord / Admin | PDF performance marksheet |
| GET | `/api/documents/:courseId/consent-letter` | Authenticated | PDF consent letter template |
| GET | `/api/documents/:courseId/acceptance-letter` | Paid Student / Admin | PDF acceptance letter |
| GET | `/api/documents/:courseId/report-guide` | Authenticated | PDF internship report guide |

## Administration (`/api/admin`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/admin/dashboard` | Coord (college) / Admin (system) | KPIs, course performance & recent activities |
| GET | `/api/admin/students` | Coord / Admin | Paginated, searchable, filtered student directory |
| GET | `/api/admin/students/:id` | Coord (own college) / Admin | Detailed student profile |
| POST | `/api/admin/bulk-upload` | Coord / Admin | CSV/XLSX import with validation, dedup & row-level errors |
| GET | `/api/admin/students/export` | Coord / Admin | Download filtered `.xlsx` Excel report |
| GET | `/api/admin/payments` | Coord / Admin | Role-scoped payments list |
| GET | `/api/admin/certificates` | Coord / Admin | Role-scoped certificates list |
| PUT | `/api/admin/certificates/:id/revoke` | SUPER_ADMIN | Revoke issued certificate |
| GET / POST | `/api/admin/coordinators` | SUPER_ADMIN | List/create college coordinators |
| GET | `/api/admin/activities` | SUPER_ADMIN | Audit/activity feed |
