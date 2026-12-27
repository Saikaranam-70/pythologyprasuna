# Digital Publishing Ecosystem Handover & Client Operations Manual

**Project Name:** Knowledge of Quantum Medicine — Digital Publishing Platform & JSS Mobile Reader  
**Primary Website:** [www.pathologyprasuna.com](https://www.pathologyprasuna.com)  
**Admin Console:** [admin.pathologyprasuna.com](https://admin.pathologyprasuna.com)  
**Backend API:** `https://api.pathologyprasuna.com`  
**Mobile Application:** JSS (Android Application — `com.kqm.jss`)  
**Client / Founder:** Dr. Siva Kumar, MBBS, MD (Pathology) — Professor of Pathology (14 Years of Teaching Experience)  
**Deliverable Date:** December 2026  
**Document Version:** 1.0.0  
**Prepared By:** Development & Delivery Team  

---

## 1. Executive Summary & Ecosystem Overview

This document serves as the official client handover package and operational manual for the **Knowledge of Quantum Medicine** digital publishing ecosystem authored by **Dr. Siva Kumar**.

The platform is engineered as a unified, commercial-grade educational publishing system consisting of four connected pillars:

1. **Public Publishing Website (`www.pathologyprasuna.com`):** A fast, SEO-fortified Next.js digital storefront where students and doctors discover books, read verified reviews, complete secure **Razorpay** checkouts, and download the **JSS** Android app.
2. **Enterprise Admin Console (`admin.pathologyprasuna.com`):** A Gmail-OTP-secured management dashboard where Dr. Siva Kumar and authorized administrators upload PDF books (with automatic background brand-logo watermarking), manage pricing/coupons/categories, monitor revenue/orders, moderate reviews, edit homepage CMS content, and approve/reject reader device transfer requests.
3. **JSS Android Mobile Reader (`JSS`):** A native Kotlin + Jetpack Compose reading application designed under Google Play's **Consumption-Only ("Reader App")** policy. Readers sign in via email OTP using the same email address used at website checkout to unlock and study their purchased library comfortably with Day, Sepia, and Night modes, bookmarks, notes, background notifications, and single-device content protection.
4. **Java Spring Boot Backend & Cloud Infrastructure (`api.pathologyprasuna.com`):** A modular REST API secured with JWT tokens, RBAC, rate limiting, HMAC Razorpay verification, Cloudinary cover hosting, Brevo transactional email delivery, and MongoDB Atlas persistence.

---

## 2. Deliverables & Features Directory

### 2.1 Public Website Routes (`www.pathologyprasuna.com`)

| Page / Feature | URL Route | Description & Key Functionality |
| :--- | :--- | :--- |
| **Homepage** | `/` | Editorial hero with 3D book showcase, Featured Books carousel, Dr. Siva Kumar introduction, Subject Categories, Bestsellers, New Releases, Customer Reviews, JSS App Download section, and Footer. |
| **About Author** | `/about` | Verified academic dossier for Dr. Siva Kumar (MBBS, MD Pathology, Professor of Pathology, 14 Years Teaching Experience), teaching philosophy, and published editions. |
| **Explore Catalog** | `/books` | Dynamic catalog with search, category filter, price/rating sorting, and responsive book cards. |
| **Book Detail Page** | `/books/[slug]` | Book cover, synopsis, inside highlights, ISBN, page count, pricing/discount, Buy Now / Add to Cart actions, excerpt preview, verified reader reviews, and related titles. |
| **Categories** | `/categories` | Curated academic subject collections (Medical Education, Pathology, Clinical Education, Reference Books, plus custom admin categories). |
| **Bestsellers & New Releases** | `/bestsellers`, `/new-releases` | Dedicated dynamic showcases highlighting top-performing and newly published titles. |
| **Shopping Cart** | `/cart` & Slide-Out Drawer | Persistent client cart drawer and full cart summary view with coupon/pricing breakdown. |
| **Razorpay Checkout** | `/checkout` | Buyer email + confirmation email input, promo coupon application, live Razorpay Checkout modal, cryptographic signature verification, and JSS login instructions. |
| **Search** | `/search` | Live keyword search across book titles, pathology topics, authors, and ISBNs. |
| **Support, FAQs & Contact** | `/contact`, `/faqs`, `/support` | Interactive contact inquiry form, expandable FAQ accordion, single-device support guidance, and direct JSS Android download links. |
| **Legal & Compliance** | `/privacy-policy`, `/terms-and-conditions`, `/refund-policy` | Publishing policies, digital entitlement terms, and refund/cancellation guidelines (`noindex` excluded from transactional cart/checkout pages). |

### 2.2 Enterprise Admin Console (`admin.pathologyprasuna.com`)

| Module | Route | Key Management Capabilities |
| :--- | :--- | :--- |
| **Gmail OTP Sign-In** | `/login` | Passwordless 6-digit OTP authentication restricted strictly to `pathologyprasuna@gmail.com`. |
| **Executive Dashboard** | `/` | Live backend metrics for published/draft books, users, orders, captured revenue, pending device requests, and moderation queue. |
| **Books & Upload Wizard** | `/books`, `/books/new` | Multi-step book creation/editing, direct cover upload to Cloudinary, PDF upload with automatic per-page brand logo background watermarking, pricing/discounts, and publish status controls. |
| **Authors & Categories** | `/authors`, `/categories` | Manage author profiles, category slugs, display ordering, and SEO descriptions. |
| **Orders & Payments** | `/orders` | View Razorpay order IDs, payment status, buyer emails, invoices, and issue refunds (automatically revoking digital entitlements). |
| **Device Requests** | `/device-requests` | Review single-device replacement requests from readers who changed phones; approve/reject with audit notes (revoking old device tokens upon approval). |
| **Customers & Reviews** | `/customers`, `/reviews` | Inspect reader profiles/purchases/devices and approve or moderate verified-purchase reviews. |
| **CMS, Settings & Audit Logs** | `/cms`, `/settings`, `/audit-logs` | Edit homepage banners/hero headings, inspect system health/policies, and track every admin/system action. |

### 2.3 JSS Native Android Application (`com.kqm.jss`)

| Screen / Capability | Role in Ecosystem | Key Features |
| :--- | :--- | :--- |
| **Startup & Notifications** | Onboarding & Alerts | Brand splash, clean reader onboarding, and native Android notification permission prompt on initial launch. |
| **Email OTP Verification** | Account & Identity | Clean email sign-in sending real single-use 6-digit OTP codes via Brevo; routes first-time users to profile completion. |
| **Home, Explore & Search** | Book Discovery | Personalized greeting, notification bell badge, Continue Reading strip, subject category icons, horizontal shelves, and catalog search. |
| **Book Details** | Play-Safe Library Sync | Displays synopsis, contents, highlights, verified reviews (eligible only after purchase + opening), wishlist toggle, and **Sync My Library** with clear non-clickable website guidance. |
| **My Library & Reader** | Core Digital Reading | Filterable library (`All`, `Recent`, `Completed`), encrypted local storage, smooth page animations, portrait/landscape, Day/Sepia/Night modes, bookmarks, notes, and sync. |
| **Notifications Feed** | Background Alerts | WorkManager background sync + native Android notification channel alerts for purchases, device approvals, and new releases. |
| **Content Security** | Anti-Piracy Protection | `FLAG_SECURE` screenshot/screen-recording block on reader & OTP screens, Android Keystore encryption, 1-active-device binding, and account deletion/legal screens for Play Console approval. |

---

## 3. Account Access & Infrastructure Checklist

> **Security Note for Client:** Keep passwords, API secrets, and database connection strings stored safely in your password manager or hosting dashboard. Never share private `.env` secrets over public chat or unencrypted email.

### 3.1 Domain & DNS Management
* **Primary Domain:** `pathologyprasuna.com`
* **Live Subdomains Configured:**
  * `www.pathologyprasuna.com` — Public Publishing Website (Vercel)
  * `admin.pathologyprasuna.com` — Admin Console (Vercel)
  * `api.pathologyprasuna.com` — Java Spring Boot Backend API (AWS Lightsail + Caddy HTTPS)
* **DNS Configuration:**
  * `A` / `CNAME` records routing `www` & `admin` to Vercel
  * `A` record routing `api.pathologyprasuna.com` to the AWS Lightsail static IP (SSL auto-managed via Caddy)

### 3.2 Frontend Hosting (Vercel)
* **Platform:** Vercel (`https://vercel.com`)
* **Connected Projects:**
  * **Public Website (`apps/website`)** → `https://www.pathologyprasuna.com`
  * **Admin Panel (`apps/admin`)** → `https://admin.pathologyprasuna.com`
* **Key Vercel Environment Variables (Config):**
  * `NEXT_PUBLIC_API_URL=https://api.pathologyprasuna.com/api/v1`
  * `BACKEND_INTERNAL_URL=https://api.pathologyprasuna.com/api/v1`
  * `NEXT_PUBLIC_SITE_URL=https://www.pathologyprasuna.com`
  * `NEXT_PUBLIC_SITE_DOMAIN=pathologyprasuna.com`
  * *(Optional after Play Store launch)* `NEXT_PUBLIC_ANDROID_PLAY_URL=<Google Play Store App URL>`

### 3.3 Backend Hosting & CI/CD (AWS Lightsail + GitHub Actions)
* **Compute Host:** AWS Lightsail Linux container/VPS behind Caddy HTTPS reverse proxy (`https://api.pathologyprasuna.com`)
* **CI/CD Pipeline:** `.github/workflows/lightsail.yml` builds and verifies `backend/pom.xml` + Docker image on every push to `main`.
* **Authorized Admin Login Email:** `pathologyprasuna@gmail.com` (OTP-protected)

### 3.4 Database, Media Storage, Payments & Email
* **Primary Database:** MongoDB Atlas (`MONGODB_URI` configured securely on server; PostgreSQL migration-ready DTO/repository architecture)
* **Image & Cover CDN:** Cloudinary (`CLOUDINARY_CLOUD_NAME=dmqqn9fld`, folder `kqm-publishing`)
* **Payment Gateway:** Razorpay Live Merchant Account (`RAZORPAY_KEY_ID` & `RAZORPAY_KEY_SECRET` stored on server; Razorpay Webhook pointed to `https://api.pathologyprasuna.com/api/v1/payments/razorpay/webhook`)
* **Transactional Email & OTP:** Brevo SMTP Relay (`smtp-relay.brevo.com`, verified sender `Pathology Prasuna <pathologyprasuna@gmail.com>`)

---

## 4. Technical Architecture & Environment Configuration

### 4.1 Verified Technology Stack

| Layer | Technologies Used |
| :--- | :--- |
| **Public Website** | Next.js 16 (App Router), React, TypeScript, Tailwind CSS, Framer Motion, React Hook Form, Zod, Lucide Icons |
| **Admin Console** | Next.js 16, TypeScript, Tailwind CSS, React Hook Form, Zod, Recharts, TanStack Table |
| **Backend API** | Java 21, Spring Boot 3.4, Spring Security (JWT + RBAC), Spring Data MongoDB, Spring Mail, Razorpay Java SDK, OpenAPI/Swagger |
| **Android App (`JSS`)** | Native Kotlin, Jetpack Compose, Material 3, Hilt DI, Retrofit, OkHttp, Room DB, DataStore, Android Keystore, WorkManager |
| **Media & Storage** | Cloudinary (Covers/Images), S3-compatible `S3ObjectStorageAdapter` / Private Storage for Digital Books |

### 4.2 Server Environment Reference (`.env`)

All sensitive credentials live only in the backend server environment (never committed to Git):

```env
# Server & Brand
PORT=8080
APP_DOMAIN=pathologyprasuna.com
APP_SUPPORT_EMAIL=support@pathologyprasuna.com
ADMIN_EMAIL=pathologyprasuna@gmail.com
ADMIN_MFA_REQUIRED=false

# Database & Security
MONGODB_URI=<Configured in Server Environment>
JWT_SECRET=<Configured 512-bit Secret in Server Environment>
OTP_COOLDOWN_SECONDS=15

# CORS Origins
CORS_ALLOWED_ORIGINS=https://pathologyprasuna.com,https://www.pathologyprasuna.com,https://admin.pathologyprasuna.com,https://*.vercel.app

# Razorpay Live Credentials & Webhook Secret
RAZORPAY_KEY_ID=<Configured Live Key ID>
RAZORPAY_KEY_SECRET=<Configured Live Key Secret>
RAZORPAY_WEBHOOK_SECRET=<Configured Webhook Secret matching Razorpay Dashboard>

# Cloudinary (Covers & Media)
CLOUDINARY_CLOUD_NAME=dmqqn9fld
CLOUDINARY_API_KEY=<Configured in Server Environment>
CLOUDINARY_API_SECRET=<Configured in Server Environment>
CLOUDINARY_FOLDER=kqm-publishing

# Brevo Email / OTP Delivery
MAIL_ENABLED=true
MAIL_HOST=smtp-relay.brevo.com
MAIL_PORT=587
MAIL_USERNAME=<Configured Brevo SMTP Login>
MAIL_PASSWORD=<Configured Brevo SMTP Key>
MAIL_FROM="Pathology Prasuna <pathologyprasuna@gmail.com>"
```

---

## 5. Content Management & Day-to-Day Admin Operations

All routine publishing tasks are performed directly from **[admin.pathologyprasuna.com](https://admin.pathologyprasuna.com)** without modifying code:

1. **Signing In as Admin:**
   * Open `https://admin.pathologyprasuna.com/login` → enter `pathologyprasuna@gmail.com` → click **Send Verification OTP** → enter the 6-digit code received in Gmail.
2. **Publishing a New Book (`/books/new`):**
   * Enter Title, Subtitle, Author (`Dr. Siva Kumar`), Category, ISBN, Page Count, Price, Optional Discount Price, Synopsis, and Highlights.
   * Upload the **Cover Image** directly (stored on Cloudinary) and upload the **Book PDF** (the backend automatically embeds the Knowledge of Quantum Medicine background logo watermark onto every page without obscuring readable text).
   * Toggle **Featured / Bestseller / New Release** badges and set status to **PUBLISHED** to make it live immediately on both the website and JSS mobile app.
3. **Managing Orders & Refunds (`/orders`):**
   * Every website purchase generates an order reference (`KQM-...`) and Razorpay payment ID. Issuing a refund automatically revokes that customer's `ACTIVE` entitlement in JSS.
4. **Approving Device Replacement Requests (`/device-requests`):**
   * If a student changes or loses their mobile phone, they verify their email OTP on the new phone and submit a replacement request.
   * Review the request in **Device Requests** and click **Approve** — the old phone's session and tokens are revoked and the new phone activates immediately with all purchased books intact.
5. **Updating Website Homepage Sections (`/cms`):**
   * Edit the hero headline, subheading, Dr. Siva Kumar bio highlights, and featured announcements without touching source code.

---

## 6. Commercial Purchase & JSS Reader Workflow

Because **JSS** uses a Google Play **Consumption-Only ("Reader App")** architecture, 100% of book payments go directly into your client's Razorpay merchant bank account while keeping the Android app Play-Store compliant:

```
[ Customer Browses Book on www.pathologyprasuna.com ]
                       │
                       ▼
[ Enters Buyer Email + Pays via Razorpay Checkout ]
                       │
                       ▼
[ Backend Verifies HMAC Signature & Webhook Events ]
                       │
                       ▼
[ Grants Permanent Entitlement to Buyer's Email + Sends Confirmation Email ]
                       │
                       ▼
[ Customer Opens JSS Android App & Signs In with Same Email OTP ]
                       │
                       ▼
[ Book Appears Automatically in "My Library" (1 Active Device Bound) ]
```

### Switching Website Downloads from Direct APK to Google Play Store
* Until the Google Play Store review completes, all download buttons on the website serve the signed direct Android package (`/downloads/JSS-QuantumMedicine-Client.apk`).
* As soon as the app is live on Google Play, add **`NEXT_PUBLIC_ANDROID_PLAY_URL=<Google Play Listing URL>`** in Vercel Environment Variables (`apps/website`) and redeploy — every **Get JSS App** / **Download JSS for Android** button on the website will switch to the Google Play link automatically.

### Google Play Store Submission Reminder
* Generate a Play Store signed **App Bundle (`.aab`)** using your release upload keystore (`./gradlew bundleRelease`) and upload it to Google Play Console (local test `.apk` files use the Android debug certificate for direct USB/client testing).

---

## 7. SEO, Sitemap & Google Search Console Setup

`www.pathologyprasuna.com` includes production Search Engine Optimization configured across all public pages:

1. **Dynamic XML Sitemap & Robots Rules:**
   * Live Sitemap: `https://www.pathologyprasuna.com/sitemap.xml` (dynamically indexes the homepage, author profile, categories, published books, and support/policy pages).
   * Robots Control: `https://www.pathologyprasuna.com/robots.txt` blocks transactional pages (`/cart`, `/checkout`, `/account`, `/search`, `/api/`) while Admin Console sends `X-Robots-Tag: noindex, nofollow`.
2. **Structured Data (Schema.org JSON-LD):**
   * **`EducationalOrganization` & `WebSite` (`SearchAction`):** Brand identity and site search integration.
   * **`Person` & `ProfilePage`:** Encodes Dr. Siva Kumar's qualifications (`MBBS, MD (Pathology)`), designation (`Professor of Pathology`), and `14 Years of Teaching Experience`.
   * **`Book`, `Offer`, `AggregateRating`, `Review` & `BreadcrumbList`:** Rich snippets on every `/books/[slug]` page for Google Book & Product cards.
   * **`FAQPage`:** Enables expandable question-and-answer snippets on `/faqs`.
3. **Google Search Console Actions:**
   * Ensure `NEXT_PUBLIC_SITE_URL=https://www.pathologyprasuna.com` is set in Vercel.
   * Submit `https://www.pathologyprasuna.com/sitemap.xml` under **Sitemaps** in Google Search Console and request indexing for `/`, `/about`, `/books`, and published book pages.

---

## 8. Warranty, Maintenance & Support Scope

### 8.1 Included Post-Handover Warranty (30 Days)
For **30 days** following handover sign-off, complimentary technical support covers:
* Bug fixes across supported desktop/mobile web browsers and supported Android versions (`Android 8.0+ / API 26+`).
* Troubleshooting Razorpay webhook delivery, Brevo email OTP dispatch, or Cloudinary cover uploads.
* Minor typographical or configuration adjustments within the delivered scope.

### 8.2 Outside Free Warranty Scope
* Development of net-new modules (e.g., native iOS app rollout, live video streaming, quiz/LMS portals, or custom institutional ERP integrations).
* Third-party infrastructure fees or service changes (AWS Lightsail, MongoDB Atlas, Vercel, Razorpay fees, Brevo plan quotas, Cloudinary limits, or Google Play Developer fees).
* Major visual redesigns or architectural changes after final acceptance.

### 8.3 Ongoing Maintenance (Optional AMC)
An optional maintenance agreement covers regular dependency/security patches (Java, Spring Boot, Next.js, Android SDK target updates), MongoDB backup checks, Google Play policy compliance updates, and priority technical assistance.

---

## 9. Final Sign-off & Project Acceptance

By signing below, the Client confirms that:
1. All agreed deliverables — **Public Website (`www.pathologyprasuna.com`)**, **Admin Console (`admin.pathologyprasuna.com`)**, **Backend API (`api.pathologyprasuna.com`)**, and **JSS Android Application** — have been demonstrated, tested, and accepted.
2. Ownership and access details for domain DNS, cloud hosting, database, Cloudinary, Brevo, and Razorpay accounts have been handed over or verified under authorized credentials.
3. The 30-day warranty period commences from the date of this signed handover.

<br/>

### Client Sign-off
* **Authorized Signatory:** __________________________________________________
* **Name & Designation:** Dr. Siva Kumar, MBBS, MD (Pathology) — Professor of Pathology
* **Brand / Organization:** Knowledge of Quantum Medicine (`pathologyprasuna.com`)
* **Signature:** _____________________________________________________________
* **Date:** ________________________

<br/>

### Developer / Agency Sign-off
* **Authorized Signatory:** __________________________________________________
* **Name & Designation:** Lead Developer / Project Delivery Manager
* **Signature:** _____________________________________________________________
* **Date:** ________________________
