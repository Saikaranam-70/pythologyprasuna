# Security Threat Model & Controls

## 1. Security Architecture Baseline (OWASP ASVS / MASVS Aligned)

- **Transport & Edge:** TLS 1.3 mandatory, HSTS preload, strict CORS allowlist (`pathologyprasunna.com`, `admin.pathologyprasunna.com`), WAF + Redis-backed sliding-window rate limiting on OTP, login, checkout, and content-access endpoints.
- **Sessions & Tokens:** Short-lived JWT access tokens (10–15 min) + rotating opaque refresh tokens bound to `deviceId` (mobile) or HttpOnly/Secure/SameSite=Strict cookies (web/admin). Refresh-token reuse triggers immediate family revocation.
- **Admin Hardening:** Dedicated auth path, Argon2id password hashing, mandatory TOTP MFA, IP/login-history logging, automatic account lockout after 5 failed attempts, granular 8-role RBAC checked at controller & service layers.
- **File Upload Safety:** Admin uploads (covers, EPUB, PDF) validated by magic bytes + MIME type + max size + malware scan status before marking `CLEAN` and serving.
- **No Secret Leakage:** Production error handler sanitizes stack traces; no Razorpay secret, S3 secret, or signing keys in client bundles or mobile binaries.

---

## 2. Threat Model Matrix

| Threat Category | Attack Vector | Impact | Implemented Mitigation Controls |
|---|---|---|---|
| **1. Account Takeover (Customer)** | OTP brute force, credential stuffing, session hijacking | Unauthorized library access, profile theft | 6-digit CSPRNG OTP stored as salted hash in Redis; 5-min/10-min expiry; single-use; 60s resend cooldown; max 5 verify attempts per OTP; IP+email rate limits; security alert email on new login/device request. |
| **2. Unauthorized Reading** | Direct URL guessing, sharing book PDF/EPUB link, reading after refund | Piracy of paid Dr. Siva Kumar books | Private S3/R2 bucket with public access blocked; zero permanent URLs; `/library/{bookId}/access-token` validates `Entitlement(ACTIVE)` + `Device(ACTIVE)` + non-refunded order; 5-minute presigned URLs; immediate entitlement revocation on refund. |
| **3. Payment Fraud** | Tampered frontend price/quantity, forged Razorpay success callback, replay webhooks | Free books / financial loss | Authoritative server-side price lookup; HMAC-SHA256 payment signature verification; signed webhook verification + `payment_webhook_events` unique `eventId` deduplication; idempotency keys on order creation. |
| **4. Device Restriction Abuse** | Sharing 1 account across classroom phones, reinstalling app to reset device slot, spoofing hardware IDs | Mass account sharing | Database partial unique index `one ACTIVE device per userId`; server-issued + Keystore/Keychain-bound `installationIdHash` (no reliance on spoofable `ANDROID_ID`/MAC); admin-reviewed replacement queue; old device + all refresh tokens revoked atomically on approval. |
| **5. Admin Compromise** | Weak admin password, stolen admin JWT, privilege escalation | Catalog defacement, fraudulent refunds, unauthorized device approvals | Mandatory TOTP MFA; separate admin realm & issuer; 8 granular RBAC roles; immutable `audit_logs` on every sensitive action; session revocation & login history dashboard. |
| **6. Mobile Content Theft** | Screenshots, screen recording, rooted/jailbroken filesystem extraction, MITM proxy | Redistribution of copyrighted medical texts | **Android:** `FLAG_SECURE`, Keystore AES-GCM encrypted cache, Play Integrity, root/Frida heuristics, certificate pinning, R8 obfuscation.<br>**iOS:** Capture/recording/mirroring observers that blur content immediately, Keychain + `NSFileProtectionComplete`, App Attest, jailbreak heuristics, certificate pinning. *(Explicitly documented that iOS hardware screenshots cannot be OS-blocked via public APIs, so detection + immediate veil + audit logging are used.)* |

---

## 3. Operational Security Practices

- **Backups & Disaster Recovery:** Automated daily encrypted MongoDB snapshots + S3 versioning on `private-books` with tested quarterly restore drills.
- **Dependency & Secret Scanning:** Automated CI checks (`OWASP Dependency-Check` / `npm audit` / secret scanning pre-commit).
- **Access Logging:** Every content download/stream request records `userId`, `deviceId`, `bookId`, `ipAddress`, and timestamp in `audit_logs` for anomaly investigation.
