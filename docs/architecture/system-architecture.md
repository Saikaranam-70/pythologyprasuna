# System Architecture — Knowledge of Quantum Medicine & JSS

## 1. Official Brand, Domain & Application Identity

| Attribute | Official Value | Policy |
|---|---|---|
| **Publishing Brand** | **KNOWLEDGE OF QUANTUM MEDICINE** | Configurable via CMS/System Settings, never hard-coded without override. |
| **Founder / Author** | **Dr. Siva Kumar** | Strictly preserve actual identity and supplied photograph. |
| **Qualifications** | **MBBS, MD (Pathology)** | Do not invent additional credentials. |
| **Designation** | **Professor of Pathology** | Editable only by verified Admin CMS actions. |
| **Teaching Experience** | **14 Years** | Displayed accurately on Homepage & About page. |
| **Requested Domain** | **`pathologyprasunna.com`** | Exact spelling verified (`p-a-t-h-o-l-o-g-y-p-r-a-s-u-n-n-a . c-o-m`). Canonical domain pending DNS/ownership verification before production cutover. Never silently substitute. |
| **Mobile App Name** | **`JSS`** | Exact name `JSS` — **never** expanded into an invented acronym. |

---

## 2. JSS Mobile Application Identity

- **App Name:** `JSS`
- **Subtitle / Publisher Line (Store & Splash):** *Published by Knowledge of Quantum Medicine*
- **Iconography:** Circular deep-red & rich-gold Knowledge of Quantum Medicine crest (illuminated lamp over cross & open book) centered on a clean warm-ivory or deep-navy adaptive icon plate so `JSS` remains immediately recognizable at 48dp / 60pt home-screen sizes.
- **Role in Ecosystem:** Dedicated, secure native reading companion (Android Kotlin/Compose + iOS Swift/SwiftUI — zero WebViews) bound strictly to **1 active mobile device per customer account**.
- **Design Language:** Shared editorial academic identity (Playfair Display / serif display accents paired with native Material 3 / SF Pro UI typography, Deep Red `#9B1B24`, Rich Gold `#C89B3C`, Royal Blue `#1E4D92`, Warm Ivory `#FAF7F2` default light theme + Deep Navy `#0D1522` dark theme, plus Light / Dark / Sepia reader modes).
- **Store Compliance:** Purchases on `pathologyprasunna.com` use Razorpay; in-app mobile acquisitions must route through Google Play Billing / Apple In-App Purchase (or permitted regional billing) with unified entitlement sync via backend APIs.

---

## 3. High-Level Ecosystem Architecture

```mermaid
flowchart TB
    subgraph Clients["Client Applications"]
        WEB["Public Website<br/>pathologyprasunna.com<br/>Next.js + TS + Tailwind + shadcn/ui"]
        ADMIN["Admin Panel<br/>admin.pathologyprasunna.com<br/>Next.js + TanStack + Recharts"]
        AND["JSS Android App<br/>Kotlin + Jetpack Compose + Hilt"]
        IOS["JSS iOS App<br/>Swift + SwiftUI + Keychain"]
    end

    subgraph Edge["Edge & Security"]
        CDN["TLS / WAF / Rate Limiting / Reverse Proxy"]
    end

    subgraph Backend["Modular Spring Boot Backend (Java 21+)"]
        API["REST API Gateway (/api/v1/*)<br/>Spring Security + JWT + MFA + RBAC"]
        MOD_AUTH["Auth & OTP Module"]
        MOD_CAT["Catalog, CMS & Reviews"]
        MOD_ORD["Orders, Coupons & Razorpay"]
        MOD_ENT["Entitlements & Device Binding"]
        MOD_READ["Content Delivery & Reading Sync"]
        MOD_NOTIF["Notifications & Audit Logs"]
    end

    subgraph Data["Data & Infrastructure"]
        MONGO[("MongoDB<br/>26 Core Collections")]
        REDIS[("Redis<br/>OTP, Rate Limits, Sessions, Idempotency")]
        S3[("Private Object Storage<br/>S3 / Cloudflare R2 / MinIO")]
    end

    subgraph External["External Services"]
        RZP["Razorpay Orders & Signed Webhooks"]
        MAIL["Transactional Email (SMTP / Provider)"]
        PUSH["FCM (Android) & APNs (iOS)"]
        ATTEST["Play Integrity & Apple App Attest"]
    end

    WEB --> CDN
    ADMIN --> CDN
    AND --> CDN
    IOS --> CDN
    CDN --> API

    API --> MOD_AUTH & MOD_CAT & MOD_ORD & MOD_ENT & MOD_READ & MOD_NOTIF

    MOD_AUTH --> MONGO & REDIS & MAIL
    MOD_CAT --> MONGO & S3
    MOD_ORD --> MONGO & REDIS & RZP
    MOD_ENT --> MONGO & REDIS & ATTEST
    MOD_READ --> MONGO & REDIS & S3
    MOD_NOTIF --> MONGO & MAIL & PUSH
```

### Architectural Boundaries
1. **Strict Backend Authority:** Neither the Next.js website nor JSS mobile apps ever compute final prices, grant entitlements from client callbacks, or hold Razorpay secrets / S3 private keys.
2. **Modular Monolith (Clean Layering):** Controller → Application/Service → Domain → Infrastructure/Repository. Domain entities use UUID string/binary identifiers and avoid Mongo-specific leakage so PostgreSQL migration remains isolated to the Infrastructure layer.
3. **Private Content Isolation:** Book EPUBs/PDFs never reside in MongoDB or public buckets. All reading streams/chunks pass entitlement + active-device verification before issuing short-lived, single-use/time-bounded delivery URLs or encrypted stream responses.

---

## 4. Premium Book Reader Architecture (JSS Android & iOS)

The JSS Book Reader is engineered as a distraction-free academic reading studio rather than a generic file viewer.

```mermaid
flowchart LR
    U["Reader Screen<br/>(Compose / SwiftUI)"] --> VM["Reader ViewModel<br/>StateFlow / ObservableObject"]
    VM --> UC["Domain UseCases<br/>(OpenBook, SyncProgress, SaveAnnotation)"]
    UC --> ENT["Entitlement & Device Gate<br/>(Active Device Token + Attestation)"]
    UC --> CACHE["Encrypted Local Cache<br/>(Android Keystore AES-GCM / iOS Keychain + FileProtection)"]
    UC --> ENGINE["Dual Format Engine<br/>EPUB Reflowable Engine | PDF Page Renderer"]
    UC --> SYNC["Backend Sync<br/>/api/v1/reading/*"]
    U --> PROT["Screen Protection Layer<br/>Android: FLAG_SECURE<br/>iOS: Capture Observer + Blur Overlay"]
```

### Format & Rendering Pipeline
1. **EPUB Engine (Reflowable Academic Layout):**
   - Native chapter/spine parser + clean paginated/scroll rendering without unrestricted browser WebView escape hatches (JavaScript disabled except deterministic pagination/highlight bridge, zero external network requests).
   - Controls: Font family (Editorial Serif / Clean Sans), Font size (`14sp–26sp`), Line spacing (`1.2x–1.8x`), Page margins (Compact / Standard / Wide), Theme (`Light` `#FAF7F2`, `Dark` `#0F141D`, `Sepia` `#F4ECD8`).
   - Full Table of Contents, in-book full-text search, text selection highlights (color-coded), and margin notes synced to `/api/v1/reading`.
2. **PDF Engine (Fixed-Layout Medical Plates & Textbooks):**
   - Native hardware-accelerated renderer (`PdfRenderer` on Android, `PDFKit` on iOS) wrapped in a custom paged/zoomable viewport with smooth swipe/tap page turning, thumbnail scrubber, TOC outline navigation, page-level bookmarks, and vector/text search where embedded text exists.
   - Dark / Sepia comfort filter modes (invert/warm-tint overlay preserving legibility without harsh glare).
3. **Offline & Encrypted Storage:**
   - Purchased books fetched via authenticated `/api/v1/library/{bookId}/content-access` with device-bound short-lived access token.
   - Encrypted at rest using per-book keys wrapped by **Android Keystore** / **iOS Keychain** (`NSFileProtectionComplete`).
   - Keys are wiped immediately on logout, device revocation, or entitlement expiration.
4. **Screen & Capture Protection:**
   - **Android:** `WindowManager.LayoutParams.FLAG_SECURE` on reader, library preview, and sensitive auth screens; app-switcher blanking; Play Integrity + root/debugger heuristics.
   - **iOS:** `UIScreen.capturedDidChangeNotification` + `UIApplication.userDidTakeScreenshotNotification` to immediately obscure reader viewport during screen recording/mirroring and log capture events; App Attest + jailbreak heuristics; app-switcher privacy snapshot veil. *(Transparently documented: iOS does not offer a public OS-level API to hard-block physical hardware screenshots, so capture detection + immediate content obscuring + watermarking/audit logging provide the strongest sanctioned defense.)*

---

## 5. Storage, Delivery & Notifications

- **Object Storage Abstraction (`ObjectStoragePort`):** Unified S3 SDK v2 client supporting AWS S3, Cloudflare R2, and local MinIO via configuration (`storage.provider`, `storage.endpoint`, `storage.private-bucket`, `storage.public-bucket`).
  - `public-assets` bucket/prefix: optimized book covers, category banners, Dr. Siva Kumar portrait.
  - `private-books` bucket/prefix: master EPUB, PDF, and sample preview files (`SSE-S3` / KMS encrypted, block public access enforced).
- **Notifications:**
  - **Email (Spring Mail):** OTP codes, welcome/registration, Razorpay purchase receipts & invoice PDFs, payment failure alerts, device replacement status updates, security login alerts.
  - **Push (FCM + APNs):** New book releases, order updates, device replacement approval/rejection, optional reading reminders, publisher announcements.

---

## 6. Phased Implementation Checklist

| Phase | Scope | Exit Criteria |
|---|---|---|
| **Phase 1** | Analysis, `/details` audit, logo direction, design system, architecture, MongoDB + PG mapping, API contracts, security threat model | All Phase 1 docs complete; client confirms domain & missing handwritten concept image |
| **Phase 2** | Public Website (`apps/website` — Next.js, Tailwind, shadcn/ui, Framer Motion, GSAP, SEO, Light/Dark, Cart/Checkout UI) | All public pages, book catalog/detail, Dr. Siva Kumar About page, responsive + SEO verified |
| **Phase 3** | Java 21 Spring Boot Backend (`backend` — 20 modules, MongoDB, Redis, S3/MinIO, Razorpay orders+webhooks, OTP, 1-device binding, Swagger) | Backend compiles cleanly, Swagger live, unit + integration tests pass |
| **Phase 4** | Admin Panel (`apps/admin` — Next.js, TanStack Table/Query, Recharts, MFA + 8 RBAC roles, multi-step book upload, device request queue, CMS) | Full CRUD + analytics + device approval workflows connected to backend |
| **Phase 5** | JSS Android App (`apps/android` — Kotlin, Compose, Material 3, Hilt, Room, Keystore, `FLAG_SECURE`, EPUB/PDF Reader) | All 20 screens functional, compiles, ViewModel/Reader/Security tests pass |
| **Phase 6** | JSS iOS App (`apps/ios` — Swift, SwiftUI, Keychain, App Attest, capture obscuring, EPUB/PDF Reader) | All 20 screens functional, Swift tests & architecture complete |
| **Phase 7** | End-to-End Integration (Website ↔ Backend ↔ Admin ↔ S3/MinIO ↔ Razorpay ↔ Android/iOS JSS) | Complete purchase-to-reader & lost-device replacement flows verified |
| **Phase 8** | Security Hardening & QA (OWASP checks, webhook idempotency, rate-limit & RBAC tests, Lighthouse/SEO) | All test suites pass; zero critical/high security findings |
| **Phase 9** | Production Readiness (`infrastructure` — Docker/Terraform/Nginx, DNS `pathologyprasunna.com`, signing/store prep, runbooks) | Deployment manifests & verification runbooks complete |
