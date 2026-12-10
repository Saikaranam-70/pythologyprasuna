# Production Deployment & App Release Runbook — Knowledge of Quantum Medicine (`JSS`)

**Brand:** KNOWLEDGE OF QUANTUM MEDICINE  
**Client:** Dr. Siva Kumar (`MBBS, MD (Pathology)`, Professor of Pathology, 14 Years Teaching Experience)  
**Primary Domain:** `pathologyprasunna.com`  
**Mobile Application Name:** `JSS`

---

## 1. Domain & DNS Verification (`pathologyprasunna.com`)
Before provisioning production infrastructure or issuing certificates:
1. Verify domain ownership & registrar control for `pathologyprasunna.com` in the client's DNS registrar.
2. Create DNS records:
   - `A` / `ALIAS`: `pathologyprasunna.com` → Production load balancer / VPS public IP
   - `CNAME`: `www.pathologyprasunna.com` → `pathologyprasunna.com`
   - `A` / `CNAME`: `admin.pathologyprasunna.com` → Production reverse proxy IP
   - `A` / `CNAME`: `api.pathologyprasunna.com` → Production reverse proxy IP
   - `TXT` / `DKIM` / `SPF` / `DMARC`: Transactional email verification for `noreply@pathologyprasunna.com`
3. Issue TLS certificates (Let's Encrypt Certbot SAN for all four hostnames) and confirm `https://pathologyprasunna.com` serves HTTP/2 with HSTS enabled.
4. Confirm `/swagger-ui.html` and `/v3/api-docs` are restricted or disabled in production firewalls/Nginx unless explicitly allowlisted for engineering VPN.

## 2. Database, Object Storage & Payment Gateway Hardening
1. **MongoDB Atlas (Primary):**
   - Enable TLS/SCRAM-SHA-256 auth, IP allowlist restricted to backend nodes, daily automated snapshots with point-in-time recovery.
   - Verify `MongoIndexInitializer` partial unique indexes (`user_active_device_unique_idx`, `user_book_active_entitlement_unique_idx`) exist.
2. **Private Object Storage (AWS S3 / Cloudflare R2):**
   - Block all public ACLs/bucket access (`BlockPublicAcls=true`, `BlockPublicPolicy=true`) on `STORAGE_PRIVATE_BUCKET` (`kqm-private-books`).
   - Enable versioning & server-side encryption (`SSE-S3` / `SSE-KMS`).
   - Grant backend IAM role least-privilege `s3:PutObject` and `s3:GetObject` (presigned 300s TTL only).
3. **Razorpay Live Cutover:**
   - Rotate test keys to live `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` (secrets stored only in runtime secret manager, never committed or exposed in Next.js/mobile clients).
   - Register webhook URL `https://api.pathologyprasunna.com/api/v1/payments/razorpay/webhook` in Razorpay Dashboard with events `payment.captured`, `payment.failed`, `refund.processed` and configure `RAZORPAY_WEBHOOK_SECRET`.

## 3. Certificate Pinning Hash Extraction
After `https://api.pathologyprasunna.com` TLS certificate is issued, compute the SPKI SHA-256 pins for both the active certificate and backup CA certificate:
```bash
openssl s_client -servername api.pathologyprasunna.com -connect api.pathologyprasunna.com:443 </dev/null 2>/dev/null \
  | openssl x509 -pubkey -noout \
  | openssl pkey -pubin -outform der \
  | openssl dgst -sha256 -binary \
  | openssl enc -base64
```
Inject both primary and backup SPKI hashes into:
- Android: `apps/android/app/src/main/java/com/kqm/jss/di/AppModule.kt`
- iOS: `apps/ios/JSS/Security/CertificatePinningDelegate.swift`

## 4. `JSS` Android Release Signing & Google Play Checklist
1. Generate upload keystore outside Git (`keytool -genkey -v -keystore kqm-jss-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias jss_release`).
2. Configure `signingConfigs.release` via local environment variables / CI secrets (never commit `.jks` or passwords).
3. Build signed App Bundle: `gradle bundleRelease --no-daemon` (R8 minification & resource shrinking enabled via `proguard-rules.pro`).
4. Enable Google Play Integrity API in Google Cloud Console linked to Google Play Console app `com.kqm.jss`.
5. Complete Google Play Billing compliance declaration if enabling digital purchases directly inside the Android app, or restrict in-app flow to synced website-purchased library access as compliant with Google Play Store policy.

## 5. `JSS` iOS Release Signing & Apple App Store Checklist
1. Generate `JSS.xcodeproj` on macOS: `cd apps/ios && xcodegen generate`.
2. Update `DEVELOPMENT_TEAM` in `apps/ios/project.yml` and switch `JSS.entitlements` `aps-environment` + `appattest-environment` to `production`.
3. Upload APNs `.p8` key to push provider (`app.notifications.apns-enabled=true`) and verify DeviceCheck App Attest capability in Apple Developer Portal for bundle ID `com.kqm.jss`.
4. Verify capture-protection UX (`CaptureProtectionManager`) and Apple In-App Purchase / StoreKit 2 policy compliance before App Store Review submission.

## 6. Monitoring, Backups & Incident Runbooks
- **Health Checks:** `GET /actuator/health` monitored every 30s (`website:3000`, `admin:3001`, `backend:8080`).
- **Automated Backup Verification:** Weekly `mongorestore` test into isolated staging cluster to validate backup integrity.
- **Admin Compromise Response:** Rotate `JWT_SECRET`, revoke admin sessions in Redis, disable compromised admin account, audit `/api/v1/admin/audit-logs`.
