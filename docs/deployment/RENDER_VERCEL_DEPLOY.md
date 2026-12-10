# Render (Backend) & Vercel (Website + Admin) Deployment Guide

## 1. Deploy Backend on Render (`backend`)

This repository includes a root Blueprint at [render.yaml](../../render.yaml) and Docker build at [Dockerfile](../../backend/Dockerfile).

### Option A: Blueprint Deploy
1. Push the repository to GitHub/GitLab.
2. In Render, click **New + -> Blueprint** and select this repository.
3. Render detects `render.yaml` (`rootDir: backend`, `runtime: docker`, `healthCheckPath: /actuator/health`).
4. Fill in required `sync: false` secrets:
   - `MONGODB_URI`: MongoDB Atlas standard/seed connection string (`mongodb://...` or `mongodb+srv://...`)
   - `CORS_ALLOWED_ORIGINS`: include your Vercel website & admin URLs plus custom domain, e.g. `https://*.vercel.app,https://pathologyprasunna.com,https://www.pathologyprasunna.com,https://admin.pathologyprasunna.com`
   - Cloudinary permanent cover & portrait storage: `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_FOLDER=kqm-publishing`
   - Optional for demo testing: `DEV_FIXED_OTP=123456`, `ADMIN_MFA_REQUIRED=false`, `SEED_SAMPLE_DATA=true`
   - Optional production book storage (`STORAGE_*`) & `RAZORPAY_*` keys.

### Render Port & Health Notes
- `backend/src/main/resources/application.yml` binds `${PORT:${SERVER_PORT:8080}}` so Render's dynamic `PORT` works automatically.
- `REDIS_HEALTH_CHECK` defaults to `false` so `/actuator/health` stays `UP` even without a Render Redis instance (rate limiting and refresh tokens gracefully fall back in-memory until Redis is attached).

---

## 2. Deploy Public Website on Vercel (`apps/website`)

1. In Vercel, click **Add New... -> Project** and import this repository.
2. Set **Root Directory** to `apps/website`.
3. Add Environment Variables:
   - `NEXT_PUBLIC_API_URL=https://<your-render-service>.onrender.com/api/v1`
   - `BACKEND_INTERNAL_URL=https://<your-render-service>.onrender.com/api/v1`
   - `NEXT_PUBLIC_SITE_URL=https://pathologyprasunna.com` (or your Vercel URL initially)
4. Deploy. Connect custom domain `pathologyprasunna.com` once verified.

---

## 3. Deploy Admin Panel on Vercel (`apps/admin`)

1. In Vercel, import the same repository as a **second Vercel project**.
2. Set **Root Directory** to `apps/admin`.
3. Add Environment Variable:
   - `NEXT_PUBLIC_API_URL=https://<your-render-service>.onrender.com/api/v1`
4. Deploy. Update `CORS_ALLOWED_ORIGINS` on Render if using a custom domain such as `https://admin.pathologyprasunna.com`.

---

## 4. Point JSS Android Release Build to Render

Build the release APK/AAB against your live Render URL without editing source code:

```powershell
.\gradlew.bat assembleRelease -PRENDER_API_URL=https://<your-render-service>.onrender.com/api/v1/
```
