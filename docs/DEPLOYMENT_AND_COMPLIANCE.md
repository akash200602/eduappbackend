# Production Deployment, Security & Compliance Checklist

This application is structured cleanly and verified with automated backend integration tests and a strict frontend TypeScript/Vite production build. However, **compiling and passing local tests does not by itself make a deployment production-ready**. Review every item below before handling live student records or payments.

## 1. Switching from Mock Payments to Live Razorpay
In `backend/.env` / deployment secrets:
```env
PAYMENT_PROVIDER=RAZORPAY
RAZORPAY_KEY_ID=rzp_live_xxxxxxxxxxxxxx
RAZORPAY_KEY_SECRET=your_live_razorpay_secret
```
- The backend `PaymentService` already validates `HMAC-SHA256(orderId + "|" + paymentId, razorpayKeySecret)` using constant-time `MessageDigest.isEqual`.
- Never expose `RAZORPAY_KEY_SECRET` to the React frontend.
- For full production checkout, call Razorpay's `POST https://api.razorpay.com/v1/orders` API server-side inside `PaymentService.createOrder`, load `https://checkout.razorpay.com/v1/checkout.js` on the frontend, and also configure a **Razorpay webhook** (`payment.captured`) with webhook signature verification to handle dropped browser sessions.

## 2. Switching from Local File Storage to Cloud Object Storage
Currently `FileStorageService` writes validated files (extension allowlist, 10 MB cap, UUID names, canonical path check) into `./uploads`.
For production:
- Replace `FileStorageService` with **AWS S3**, **Google Cloud Storage**, or **Cloudflare R2** using private buckets.
- Serve downloads via short-lived **pre-signed URLs** generated only after verifying ownership/role in the backend controller.
- Add malware scanning (e.g., ClamAV / cloud scan webhook) for student-uploaded assignment files.

## 3. Production Database (PostgreSQL) & Migrations
Activate the production Spring profile:
```env
SPRING_PROFILES_ACTIVE=prod
DATABASE_URL=jdbc:postgresql://your-host:5432/eduintern?sslmode=require
DB_USERNAME=eduintern_app
DB_PASSWORD=<strong-secret>
```
- Use **Flyway** or **Liquibase** schema migrations before setting `spring.jpa.hibernate.ddl-auto=validate`.
- Enable automated daily backups and point-in-time recovery.

## 4. Production Environment Variables & Security Hardening
- Set `APP_DEV_MODE=false` and `SEED_ENABLED=false` (removes demo OTP hints and demo accounts).
- Set `VITE_APP_ENV=production` on the frontend build (hides demo credential panel on login).
- Generate a unique `JWT_SECRET` with at least 64 random bytes.
- Set `COOKIE_SECURE=true` behind HTTPS/TLS termination (Nginx, ALB, or Cloudflare).
- Restrict `CORS_ALLOWED_ORIGINS` to your exact HTTPS frontend domain(s).
- Replace in-memory rate limiting with a distributed store (Redis / API Gateway / WAF) when running multiple backend replicas.
- Integrate a real email/SMS provider (SES, SendGrid, MSG91, Twilio) inside `AuthService.requestOtp` so OTPs are never logged.

## 5. Academic Compliance & Governance
- **UGC / University Approval**: Do not represent platform-issued training certificates as UGC-approved or credit-bearing unless backed by a signed MoU and formal university ordinance/academic council approval.
- Customize `approvalDisclaimer` and `academicCreditNote` per university via `/api/universities/:id`.
- Publish Terms of Service, Privacy Policy, Refund/Cancellation Policy, and Data Retention rules under India's **DPDP Act** (including grievance officer contact details and consent logs).
