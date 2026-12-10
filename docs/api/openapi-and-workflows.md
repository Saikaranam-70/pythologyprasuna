# API Specifications, Razorpay Checkout & Device Replacement Workflows

## 1. Versioned REST API Surface (`/api/v1`)

All endpoints return structured JSON envelopes `{ success, data, error, timestamp, correlationId }` and are documented via Springdoc OpenAPI 3 (`/swagger-ui.html`, `/v3/api-docs`).

### 1.1 Public & Customer Auth (`/api/v1/auth`)
| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/v1/auth/otp/request` | Request 6-digit single-use email OTP (rate-limited, 60s cooldown, 10-min TTL) |
| `POST` | `/api/v1/auth/otp/verify` | Verify OTP; returns web session cookie/JWT or triggers mobile device-check step |
| `POST` | `/api/v1/auth/token/refresh` | Rotate refresh token (detects reuse and revokes token family) |
| `POST` | `/api/v1/auth/logout` | Revoke current session/refresh token |
| `POST` | `/api/v1/auth/admin/login` | Admin email + password step (returns MFA challenge token) |
| `POST` | `/api/v1/auth/admin/mfa/verify` | Verify TOTP MFA code; issues short-lived Admin JWT + audit log |

### 1.2 Users & Profile (`/api/v1/users`)
| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/v1/users/me` | Fetch customer profile + reading preferences + active device summary |
| `PATCH` | `/api/v1/users/me` | Update full name, phone, country, preferred language, reading theme preferences |
| `GET` | `/api/v1/users/me/wishlist` | List wishlisted books |
| `POST` | `/api/v1/users/me/wishlist/{bookId}` | Add book to wishlist |
| `DELETE` | `/api/v1/users/me/wishlist/{bookId}` | Remove book from wishlist |

### 1.3 Catalog: Books, Categories, Authors & CMS (`/api/v1/books`, `/categories`, `/authors`)
| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/v1/books` | Search & filter (`q`, `category`, `author`, `minPrice`, `maxPrice`, `minRating`, `sort`, `featured`, `bestseller`, `page`, `size`) |
| `GET` | `/api/v1/books/suggestions` | Fast autocomplete suggestions |
| `GET` | `/api/v1/books/{slug}` | Full book detail + verified ratings + sample preview availability |
| `GET` | `/api/v1/books/{slug}/preview` | Watermarked sample preview (only if `previewEnabled == true`) |
| `GET` | `/api/v1/categories` | Active categories with `publishedBookCount > 0` |
| `GET` | `/api/v1/authors` / `/{slug}` | Author directory & Dr. Siva Kumar verified profile |
| `GET` | `/api/v1/cms/public/{sectionKey}` | Public homepage hero, About page, FAQs, legal pages |

### 1.4 Orders & Razorpay Payments (`/api/v1/orders`, `/api/v1/payments`)
| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/v1/orders/quote` | Server-side calculation of book prices, coupon validation, taxes, total |
| `POST` | `/api/v1/orders` | Create `Order` + Razorpay Order (`amount` locked server-side, idempotency key required) |
| `GET` | `/api/v1/orders` | Customer order history & invoices |
| `GET` | `/api/v1/orders/{orderId}` | Order status & receipt |
| `POST` | `/api/v1/payments/razorpay/verify` | Verify `razorpay_order_id`, `razorpay_payment_id`, `razorpay_signature` via HMAC-SHA256 |
| `POST` | `/api/v1/payments/razorpay/webhook` | Signed Razorpay webhook receiver (`X-Razorpay-Signature`, event-id deduplication) |

### 1.5 Library, Content Delivery & Reading Sync (`/api/v1/library`, `/api/v1/reading`)
| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/v1/library` | Customer's entitled books + progress percentages + recently read |
| `POST` | `/api/v1/library/{bookId}/access-token` | Requires active entitlement + verified **ACTIVE** mobile device; issues 5-min signed access URL/key |
| `GET` | `/api/v1/reading/{bookId}/progress` | Fetch saved CFI/page & reading stats |
| `PUT` | `/api/v1/reading/{bookId}/progress` | Sync reading position, page, elapsed time |
| `GET/POST/DELETE` | `/api/v1/reading/{bookId}/bookmarks` | Manage page/location bookmarks |
| `GET/POST/PATCH/DELETE` | `/api/v1/reading/{bookId}/notes` | Manage highlights & notes |

### 1.6 Device Binding & Replacement (`/api/v1/devices`)
| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/v1/devices/register` | Bind device after OTP + attestation check; returns `ACTIVE` or `DEVICE_LIMIT_CONFLICT` |
| `GET` | `/api/v1/devices/current` | Inspect current active device + pending replacement request status |
| `POST` | `/api/v1/devices/replacement-requests` | Submit lost/new phone replacement request with reason |
| `GET` | `/api/v1/devices/replacement-requests` | Customer's device request history |

### 1.7 Reviews (`/api/v1/reviews`)
| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/v1/reviews/book/{bookId}` | Approved reviews for a book |
| `POST` | `/api/v1/reviews` | Submit review (verified against `entitlements`; enters moderation queue) |
| `POST` | `/api/v1/reviews/{reviewId}/report` | Flag abusive review for moderation |

### 1.8 Admin Panel (`/api/v1/admin/*` — RBAC Protected)
- `/api/v1/admin/dashboard/summary` & `/analytics`
- `/api/v1/admin/books` (CRUD, publish/unpublish/schedule, presigned S3 upload for covers + EPUB/PDF)
- `/api/v1/admin/authors`, `/api/v1/admin/categories`
- `/api/v1/admin/customers` (profiles, entitlements, suspend/reactivate, audit trail)
- `/api/v1/admin/orders`, `/api/v1/admin/payments/{id}/refund`
- `/api/v1/admin/device-requests` (list, view existing vs requested device, approve/reject/request verification)
- `/api/v1/admin/reviews/moderation`
- `/api/v1/admin/cms/{sectionKey}`, `/api/v1/admin/settings/{settingKey}`
- `/api/v1/admin/audit-logs`, `/api/v1/admin/roles`

---

## 2. Razorpay Checkout & Webhook Workflow

```mermaid
sequenceDiagram
    actor C as Customer (Web)
    participant W as Next.js Website
    participant B as Spring Boot Backend
    participant R as Razorpay API
    participant DB as MongoDB + Redis

    C->>W: Click "Proceed to Checkout"
    W->>B: POST /api/v1/orders (bookIds, couponCode, Idempotency-Key)
    B->>DB: Re-fetch authoritative book prices + tax + coupon
    B->>R: Create Razorpay Order (amountMinor, currency, receipt=orderNumber)
    R-->>B: razorpay_order_id
    B->>DB: Save Order(CREATED) + Payment(INITIATED)
    B-->>W: { orderId, razorpayOrderId, amountMinor, keyId }
    W->>C: Open Razorpay Checkout Modal
    C->>R: Complete UPI / Card / NetBanking
    R-->>W: { razorpay_payment_id, razorpay_order_id, razorpay_signature }
    W->>B: POST /api/v1/payments/razorpay/verify
    B->>B: Verify HMAC-SHA256(order_id + "|" + payment_id, keySecret)
    B->>DB: Mark Payment(CAPTURED), Order(PAID), Grant Entitlement(ACTIVE)
    B-->>W: Order Confirmed + Receipt

    Note over R,B: Async Authoritative Reconciliation
    R->>B: POST /api/v1/payments/razorpay/webhook (X-Razorpay-Signature)
    B->>B: Verify Webhook Signature + Check payment_webhook_events(eventId)
    alt Duplicate eventId
        B-->>R: 200 OK (IGNORED_DUPLICATE)
    else payment.captured / order.paid
        B->>DB: Idempotently ensure Order(PAID) & Entitlement(ACTIVE)
        B->>C: Queue Confirmation Email + Invoice PDF + Push
    else payment.failed / refund.processed
        B->>DB: Update Payment/Order/Entitlement status + Audit Log
    end
```

**Non-Negotiable Payment Rules:**
1. Client never sends authoritative prices; backend computes totals from `books`.
2. Signature verification uses constant-time HMAC-SHA256 comparison.
3. Both `/verify` and `/webhook` run inside an idempotent state-transition guard so an entitlement is created exactly once.
4. `keySecret` and `webhookSecret` exist solely in backend environment/KMS, never in Next.js public env or mobile apps.

---

## 3. One-Device Restriction & Lost-Device Replacement Workflow

```mermaid
sequenceDiagram
    actor U as Customer
    participant APP as JSS Mobile App (Android/iOS)
    participant API as Spring Boot Backend
    participant ADM as Admin Panel

    U->>APP: Install JSS on New Phone & Enter Email
    APP->>API: POST /api/v1/auth/otp/request
    API-->>U: Email 6-digit OTP
    U->>APP: Submit OTP
    APP->>API: POST /api/v1/devices/register (installationSecretHash, model, attestationToken)
    API->>DB: Query active device_registrations for userId

    alt No Active Device Exists
        API->>DB: Insert Device(ACTIVE) + Issue Device-Bound Refresh Token
        API-->>APP: 200 OK (Device Activated -> Enter Home)
    else Existing Active Device Detected (Different Installation)
        API-->>APP: 409 DEVICE_LIMIT_CONFLICT (masked existing device name + lastSeenAt)
        APP->>U: Show "One Active Device Policy" + Replacement Request Form
        U->>APP: Submit Reason ("Lost old phone / Upgraded")
        APP->>API: POST /api/v1/devices/replacement-requests
        API->>DB: Save Request(PENDING) + Notify Admin
        ADM->>API: Admin reviews old vs new device + history
        alt Admin Approves
            API->>DB: Revoke Old Device + Invalidate all Old Refresh Tokens
            API->>DB: Activate New Device(ACTIVE) + Write Audit Log
            API-->>U: Email & Push Notification ("New Device Approved")
            U->>APP: Re-open JSS -> Authenticated & Library Synced
        else Admin Rejects / Requests Info
            API->>DB: Update Request + Write Audit Log
            API-->>U: Email Notification with support instructions
        end
    end
```

**Anti-Bypass Guarantees:**
- App reinstalls generate a new installation key (on Android Keystore / iOS Keychain) — **reinstallation never grants a second active slot** because the server enforces `partialUnique(userId, status == "ACTIVE")` and binds refresh tokens to `deviceId`.
- If a compromised/cloned token is presented from an unrecognized `installationIdHash`, the session is immediately revoked and flagged in `audit_logs`.
