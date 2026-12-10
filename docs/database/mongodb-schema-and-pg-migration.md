# MongoDB Schema Design & PostgreSQL Migration Plan

## 1. Core Persistence Rules

1. **UUID Primary Keys:** Every entity uses a canonical UUIDv4 string (`_id` / `id`, e.g., `"550e8400-e29b-41d4-a716-446655440000"`) rather than MongoDB `ObjectId` so records migrate 1:1 to PostgreSQL `UUID` columns without re-keying foreign references.
2. **No Binary Blobs in MongoDB:** EPUBs, PDFs, cover images, promotional graphics, and portraits are stored strictly in private/public S3-compatible object storage (`book_assets`, `book_content_versions` store metadata + object keys + SHA-256 checksums only).
3. **Consistent Audit Timestamps:** All collections include `createdAt`, `updatedAt` (ISO-8601 UTC), and `deletedAt` where soft-archival applies.
4. **Repository Isolation:** Domain services depend on Java repository ports (`BookRepository`, `OrderRepository`, etc.); Spring Data MongoDB annotations live only in `infrastructure.persistence.mongo` documents/mappers.

---

## 2. MongoDB Collections (26 Collections)

### Identity, RBAC & Devices
1. **`users`**
   - `_id` (UUID), `email` (unique, lowercase), `status` (`ACTIVE`, `SUSPENDED`, `DELETED`), `emailVerified` (bool), `lastLoginAt`, `createdAt`, `updatedAt`.
   - Indexes: `unique(email)`, `index(status)`.
2. **`user_profiles`**
   - `_id` (UUID), `userId` (unique UUID ref → `users`), `fullName`, `phone` (optional), `country`, `preferredLanguage`, `readingPreferences` (`{ theme, fontSize, lineSpacing, marginPreset }`), `updatedAt`.
   - Indexes: `unique(userId)`.
3. **`admins`**
   - `_id` (UUID), `email` (unique), `passwordHash` (Argon2id/BCrypt), `fullName`, `roleIds` (`UUID[]`), `mfaEnabled` (bool), `mfaSecretEncrypted`, `status` (`ACTIVE`, `LOCKED`, `DISABLED`), `failedLoginAttempts`, `lockedUntil`, `lastLoginAt`, `lastLoginIp`, `createdAt`, `updatedAt`.
   - Indexes: `unique(email)`, `index(status)`.
4. **`roles`**
   - `_id` (UUID), `code` (unique: `SUPER_ADMIN`, `ADMINISTRATOR`, `BOOK_MANAGER`, `CONTENT_MANAGER`, `ORDER_MANAGER`, `CUSTOMER_SUPPORT`, `FINANCE_MANAGER`, `READ_ONLY_ANALYST`), `name`, `description`, `permissionCodes` (`string[]`), `createdAt`, `updatedAt`.
   - Indexes: `unique(code)`.
5. **`permissions`**
   - `_id` (UUID), `code` (unique, e.g., `BOOK_PUBLISH`, `DEVICE_APPROVE`, `ORDER_REFUND`, `SETTINGS_WRITE`), `module`, `description`.
   - Indexes: `unique(code)`.
6. **`device_registrations`**
   - `_id` (UUID), `userId` (UUID), `installationIdHash` (SHA-256 of server-issued/Keystore-backed installation secret), `platform` (`ANDROID`, `IOS`), `deviceModel`, `osVersion`, `appVersion`, `attestationStatus` (`VERIFIED`, `UNVERIFIED`, `FLAGGED`), `pushToken`, `status` (`ACTIVE`, `PENDING_APPROVAL`, `REVOKED`, `REJECTED`), `refreshTokenFamilyId`, `activatedAt`, `revokedAt`, `revokedReason`, `lastSeenAt`, `createdAt`, `updatedAt`.
   - Indexes: `partialUnique(userId, where status == "ACTIVE")` — **database-enforced single active device invariant**, `index(userId, status)`, `index(installationIdHash)`.
7. **`device_replacement_requests`**
   - `_id` (UUID), `userId`, `existingDeviceId`, `requestedDeviceId`, `requestedPlatform`, `requestedDeviceModel`, `reason`, `verificationCodeRequired` (bool), `status` (`PENDING`, `INFO_REQUESTED`, `APPROVED`, `REJECTED`, `CANCELLED`), `reviewedByAdminId`, `reviewNote`, `reviewedAt`, `createdAt`, `updatedAt`.
   - Indexes: `index(status, createdAt desc)`, `index(userId, createdAt desc)`.

### Catalog & Content
8. **`books`**
   - `_id` (UUID), `slug` (unique), `title`, `subtitle`, `authorIds` (`UUID[]`), `categoryIds` (`UUID[]`), `publisher` (default `"Knowledge of Quantum Medicine"`), `isbn`, `language`, `pageCount`, `publicationDate`, `synopsis`, `descriptionHtml`, `highlights` (`string[]`), `tags` (`string[]`), `priceMinor` (integer paise), `currency` (`INR`), `discountPriceMinor` (nullable), `status` (`DRAFT`, `SCHEDULED`, `PUBLISHED`, `ARCHIVED`), `scheduledPublishAt`, `previewEnabled` (bool), `previewPagesCount`, `isFeatured` (bool), `isBestseller` (bool), `ratingAvg` (decimal), `reviewCount` (int), `activeContentVersionId` (UUID), `seo` (`{ metaTitle, metaDescription, canonicalPath }`), `createdAt`, `updatedAt`.
   - Indexes: `unique(slug)`, `index(status, publicationDate desc)`, `index(categoryIds, status)`, `text(title, subtitle, synopsis, tags)`.
9. **`authors`**
   - `_id` (UUID), `slug` (unique), `name`, `qualifications`, `designation`, `experienceYears`, `bio`, `portraitAssetId`, `isPrimaryFounder` (bool), `verifiedInfoOnly` (bool), `createdAt`, `updatedAt`.
   - Indexes: `unique(slug)`.
10. **`categories`**
    - `_id` (UUID), `slug` (unique), `name`, `description`, `seoDescription`, `bannerAssetId`, `displayOrder` (int), `status` (`ACTIVE`, `ARCHIVED`), `createdAt`, `updatedAt`.
    - Indexes: `unique(slug)`, `index(status, displayOrder asc)`.
11. **`book_assets`**
    - `_id` (UUID), `bookId` (UUID), `assetType` (`COVER_PRIMARY`, `COVER_THUMB`, `PROMO_IMAGE`, `SAMPLE_PREVIEW`), `storageProvider`, `bucket`, `objectKey`, `mimeType`, `sizeBytes`, `sha256`, `isPublic` (bool), `createdAt`.
    - Indexes: `index(bookId, assetType)`.
12. **`book_content_versions`**
    - `_id` (UUID), `bookId` (UUID), `versionNumber` (int), `format` (`EPUB`, `PDF`), `storageProvider`, `privateBucket`, `objectKey`, `sizeBytes`, `sha256`, `pageCount`, `tocJson` (parsed outline), `malwareScanStatus` (`PENDING`, `CLEAN`, `INFECTED`), `uploadedByAdminId`, `isActive` (bool), `createdAt`.
    - Indexes: `index(bookId, versionNumber desc)`, `index(bookId, isActive)`.

### Commerce, Payments & Entitlements
13. **`orders`**
    - `_id` (UUID), `orderNumber` (unique human-readable e.g. `KQM-2026-000124`), `userId`, `items` (`[{ bookId, titleSnapshot, unitPriceMinor, discountMinor, taxMinor, lineTotalMinor }]`), `couponCode`, `subtotalMinor`, `discountTotalMinor`, `taxTotalMinor`, `grandTotalMinor`, `currency`, `status` (`CREATED`, `PAYMENT_PENDING`, `PAID`, `FAILED`, `CANCELLED`, `REFUNDED`, `PARTIALLY_REFUNDED`), `invoiceNumber`, `invoiceObjectKey`, `billingAddress` (`{ name, email, phone, country, state, gstin }`), `createdAt`, `updatedAt`.
    - Indexes: `unique(orderNumber)`, `index(userId, createdAt desc)`, `index(status, createdAt desc)`.
14. **`payments`**
    - `_id` (UUID), `orderId` (UUID), `userId` (UUID), `gateway` (`RAZORPAY`, `GOOGLE_PLAY`, `APPLE_IAP`), `razorpayOrderId` (unique sparse), `razorpayPaymentId` (unique sparse), `razorpaySignatureVerified` (bool), `amountMinor`, `currency`, `status` (`INITIATED`, `AUTHORIZED`, `CAPTURED`, `FAILED`, `REFUNDED`), `failureReason`, `idempotencyKey` (unique), `refundedAmountMinor`, `reconciledAt`, `createdAt`, `updatedAt`.
    - Indexes: `index(orderId)`, `unique(razorpayOrderId, sparse)`, `unique(razorpayPaymentId, sparse)`, `unique(idempotencyKey)`.
15. **`payment_webhook_events`**
    - `_id` (UUID), `gateway`, `eventId` (unique — Razorpay `x-razorpay-event-id` / payload event id), `eventType`, `signatureValid` (bool), `payloadJson`, `processingStatus` (`RECEIVED`, `PROCESSED`, `IGNORED_DUPLICATE`, `FAILED`), `errorMessage`, `receivedAt`, `processedAt`.
    - Indexes: `unique(gateway, eventId)`.
16. **`entitlements`**
    - `_id` (UUID), `userId` (UUID), `bookId` (UUID), `sourceOrderId` (UUID), `sourceType` (`WEBSITE_RAZORPAY`, `GOOGLE_PLAY`, `APPLE_IAP`, `ADMIN_GRANT`), `status` (`ACTIVE`, `REVOKED`), `grantedAt`, `revokedAt`, `revokedReason`.
    - Indexes: `unique(userId, bookId, where status == "ACTIVE")`, `index(userId, status)`.
17. **`coupons`**
    - `_id` (UUID), `code` (unique uppercase), `discountType` (`PERCENTAGE`, `FIXED_MINOR`), `discountValue`, `maxDiscountMinor`, `minOrderMinor`, `validFrom`, `validUntil`, `usageLimitTotal`, `usageLimitPerUser`, `usedCount`, `applicableCategoryIds`, `status` (`ACTIVE`, `INACTIVE`).
    - Indexes: `unique(code)`.

### Reading, Engagement & Operations
18. **`reading_progress`**
    - `_id` (UUID), `userId`, `bookId`, `contentVersionId`, `currentLocation` (EPUB CFI or PDF page number), `currentPage` (int), `totalPages` (int), `percentComplete` (decimal 0–100), `totalReadingSeconds` (long), `lastDeviceId`, `lastReadAt`, `updatedAt`.
    - Indexes: `unique(userId, bookId)`.
19. **`bookmarks`**
    - `_id` (UUID), `userId`, `bookId`, `location` (CFI / page), `label`, `excerpt`, `createdAt`.
    - Indexes: `index(userId, bookId, createdAt desc)`.
20. **`notes`**
    - `_id` (UUID), `userId`, `bookId`, `location`, `selectedText`, `highlightColor`, `noteText`, `createdAt`, `updatedAt`.
    - Indexes: `index(userId, bookId, createdAt desc)`.
21. **`reviews`**
    - `_id` (UUID), `bookId`, `userId`, `verifiedPurchase` (bool — derived server-side from `entitlements`), `rating` (1–5), `title`, `body`, `moderationStatus` (`PENDING`, `APPROVED`, `REJECTED`, `FLAGGED`), `moderatedByAdminId`, `moderationNote`, `moderatedAt`, `createdAt`, `updatedAt`.
    - Indexes: `unique(bookId, userId)`, `index(bookId, moderationStatus, createdAt desc)`.
22. **`wishlists`**
    - `_id` (UUID), `userId`, `bookId`, `addedAt`.
    - Indexes: `unique(userId, bookId)`.
23. **`notifications`**
    - `_id` (UUID), `recipientType` (`USER`, `ADMIN`), `recipientId`, `channel` (`EMAIL`, `PUSH`, `IN_APP`), `templateCode`, `title`, `body`, `metadataJson`, `deliveryStatus` (`QUEUED`, `SENT`, `FAILED`, `READ`), `readAt`, `createdAt`.
    - Indexes: `index(recipientId, createdAt desc)`.
24. **`audit_logs`**
    - `_id` (UUID, append-only), `actorType` (`USER`, `ADMIN`, `SYSTEM`, `WEBHOOK`), `actorId`, `actorIp`, `action` (e.g., `DEVICE_REPLACEMENT_APPROVED`, `BOOK_PUBLISHED`, `CONTENT_ACCESSED`), `resourceType`, `resourceId`, `beforeStateSummary`, `afterStateSummary`, `correlationId`, `createdAt`.
    - Indexes: `index(createdAt desc)`, `index(actorId, createdAt desc)`, `index(resourceType, resourceId)`.
25. **`website_content`**
    - `_id` (UUID), `sectionKey` (unique: `HERO`, `ABOUT_DR_SIVA_KUMAR`, `WHY_CHOOSE_US`, `COLLECTIONS`, `FAQS`, `FOOTER`, `LEGAL_PRIVACY`, `LEGAL_TERMS`, `LEGAL_REFUND`, `BANNERS`), `contentJson`, `seoJson`, `published` (bool), `updatedByAdminId`, `updatedAt`.
    - Indexes: `unique(sectionKey)`.
26. **`app_settings`**
    - `_id` (UUID), `settingKey` (unique: `BRAND_CONFIG`, `DOMAIN_CONFIG`, `TAX_CONFIG`, `DEVICE_POLICY`, `PAYMENT_STATUS`, `EMAIL_CONFIG`, `NOTIFICATION_CONFIG`, `MAINTENANCE_MODE`), `valueJson` (non-secret operational settings only; secrets stay in env/KMS), `updatedByAdminId`, `updatedAt`.
    - Indexes: `unique(settingKey)`.

---

## 3. MongoDB → PostgreSQL Migration Mapping

When migrating from MongoDB to PostgreSQL (`Flyway` + `Spring Data JPA`), each collection maps directly via UUID primary/foreign keys:

| MongoDB Collection | PostgreSQL Target Table(s) | Migration Notes |
|---|---|---|
| `users` | `users` | `id UUID PRIMARY KEY`, `CITEXT` or lowercase functional index on `email`. |
| `user_profiles` | `user_profiles` | `user_id UUID UNIQUE REFERENCES users(id)`, `reading_preferences JSONB`. |
| `admins` | `admins` + `admin_roles` | Normalize `roleIds[]` into join table `admin_roles(admin_id, role_id)`. |
| `roles`, `permissions` | `roles`, `permissions`, `role_permissions` | Normalize `permissionCodes[]` into `role_permissions`. |
| `books` | `books` + `book_authors` + `book_categories` + `book_tags` | Normalize `authorIds[]` & `categoryIds[]` into relational join tables; `seo JSONB`; `tsvector` GIN index for search. |
| `authors`, `categories` | `authors`, `categories` | Direct 1:1 table mapping with FK to `media_assets` / `book_assets`. |
| `book_assets`, `book_content_versions` | `book_assets`, `book_content_versions` | Direct 1:1 with `toc_json JSONB`, FK to `books(id)`. |
| `orders` | `orders` + `order_items` | Split `items[]` array into `order_items(id, order_id, book_id, ...)` for ACID financial reporting. |
| `payments`, `payment_webhook_events` | `payments`, `payment_webhook_events` | Direct 1:1 with `NUMERIC(12,0)` / `BIGINT` minor currency units and `JSONB` payload. |
| `entitlements` | `entitlements` | Partial unique index `CREATE UNIQUE INDEX uq_active_entitlement ON entitlements(user_id, book_id) WHERE status = 'ACTIVE'`. |
| `device_registrations` | `device_registrations` | Partial unique index `CREATE UNIQUE INDEX uq_active_device ON device_registrations(user_id) WHERE status = 'ACTIVE'`. |
| `device_replacement_requests` | `device_replacement_requests` | Direct 1:1 with FKs to `users`, `device_registrations`, `admins`. |
| `reading_progress`, `bookmarks`, `notes` | `reading_progress`, `bookmarks`, `notes` | Direct 1:1 with FKs to `users(id)` and `books(id)`. |
| `reviews`, `wishlists`, `coupons` | `reviews`, `wishlists`, `coupons` | Normalize `applicableCategoryIds[]` into `coupon_categories`. |
| `notifications`, `audit_logs` | `notifications`, `audit_logs` | Partition `audit_logs` by month (`RANGE (created_at)`) in PostgreSQL; `JSONB` summaries. |
| `website_content`, `app_settings` | `website_content`, `app_settings` | Direct 1:1 with `JSONB` content columns. |
