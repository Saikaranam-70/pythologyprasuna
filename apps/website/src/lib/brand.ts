export const BRAND = {
  name: process.env.NEXT_PUBLIC_BRAND_NAME || "KNOWLEDGE OF QUANTUM MEDICINE",
  shortName: "Knowledge of Quantum Medicine",
  domain: process.env.NEXT_PUBLIC_SITE_DOMAIN || "pathologyprasunna.com",
  siteUrl: process.env.NEXT_PUBLIC_SITE_URL || "https://pathologyprasunna.com",
  mobileAppName: "JSS",
  androidApp: {
    downloadUrl:
      process.env.NEXT_PUBLIC_ANDROID_PLAY_URL ||
      "/downloads/JSS-QuantumMedicine-Client.apk",
    fileName: "JSS-QuantumMedicine-Client.apk",
    isPlayStoreLive: Boolean(process.env.NEXT_PUBLIC_ANDROID_PLAY_URL),
    sizeLabel: "2.8 MB",
  },
  tagline: "Explore Knowledge. Expand Understanding.",
  description:
    "Official educational digital publishing platform of Dr. Siva Kumar (MBBS, MD (Pathology), Professor of Pathology, 14 Years of Teaching Experience). Discover medical and educational books and read securely in the JSS mobile application.",
  supportEmail: process.env.NEXT_PUBLIC_SUPPORT_EMAIL || "support@pathologyprasunna.com",
  logo: {
    primary: "/images/brand/kqm-logo-512.png",
    compact: "/images/brand/kqm-logo-192.png",
    original: "/images/brand/kqm-logo-original.jpeg",
    alt: "Knowledge of Quantum Medicine official emblem logo",
  },
  doctor: {
    name: "Dr. Siva Kumar",
    qualifications: "MBBS, MD (Pathology)",
    designation: "Professor of Pathology",
    teachingExperience: "14 Years of Teaching Experience",
    portrait: "/images/doctor/dr-siva-kumar-800.jpg",
    portraitAlt: "Dr. Siva Kumar, MBBS, MD (Pathology), Professor of Pathology",
  },
} as const;

export const SUGGESTED_SUBJECT_AREAS = [
  "Medical Education",
  "Pathology",
  "Clinical Education",
  "Reference Books",
  "General Education",
] as const;
