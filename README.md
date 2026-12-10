# Knowledge of Quantum Medicine — Digital Publishing Ecosystem (`JSS` & `pathologyprasunna.com`)

> **Founder & Lead Educator:** Dr. Siva Kumar — MBBS, MD (Pathology), Professor of Pathology (14 Years of Teaching Experience)
> **Publishing Brand:** Knowledge of Quantum Medicine
> **Public Domain (Requested):** `pathologyprasunna.com`
> **Mobile Application:** `JSS` (Native Android & Native iOS)

## Repository Structure

```text
knowledge-of-quantum-medicine/
├── details/                    # Client-supplied reference assets (originals preserved)
│   ├── ASSET_MANIFEST.md
│   ├── original-logo/          # Existing Knowledge of Quantum Medicine logo
│   ├── doctor-portrait/        # Dr. Siva Kumar's portrait
│   └── client-logo-concept/    # Client handwritten logo concept (awaiting file upload)
├── apps/
│   ├── website/                # Next.js + TS + Tailwind + shadcn/ui public store (pathologyprasunna.com)
│   ├── admin/                  # Next.js + TanStack + Recharts SaaS Admin Panel
│   ├── android/                # Native Kotlin + Jetpack Compose JSS app
│   └── ios/                    # Native Swift + SwiftUI JSS app
├── backend/                    # Java 21 + Spring Boot modular backend (MongoDB + Redis + S3/R2 + Razorpay)
├── infrastructure/             # Docker, reverse proxy, TLS, CI/CD & cloud deployment configs
├── docs/
│   ├── architecture/           # System architecture, JSS identity, logo direction & design system
│   ├── database/               # 26 MongoDB collections & PostgreSQL migration mapping
│   ├── api/                    # Versioned /api/v1 specs, Razorpay & device replacement workflows
│   ├── security/               # Threat model & mobile/backend/web security controls
│   └── deployment/             # Domain, store signing & environment runbooks
├── scripts/                    # Utility & verification scripts
├── PROJECT_STATUS.md
└── .gitignore
```

## Phase 1 Documentation

- [Asset Manifest](details/ASSET_MANIFEST.md)
- [System Architecture & JSS Identity](docs/architecture/system-architecture.md)
- [Design System & Logo Direction](docs/architecture/design-system-and-logo.md)
- [MongoDB Schemas & PostgreSQL Migration](docs/database/mongodb-schema-and-pg-migration.md)
- [API Contracts, Razorpay & Device Workflows](docs/api/openapi-and-workflows.md)
- [Security Threat Model & Controls](docs/security/threat-model-and-controls.md)
