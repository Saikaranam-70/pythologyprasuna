import type { Metadata } from "next";
import { Inter, Newsreader, Playfair_Display } from "next/font/google";
import "./globals.css";
import { ThemeProvider } from "@/components/providers/theme-provider";
import { CartProvider } from "@/components/providers/cart-provider";
import { Navbar } from "@/components/layout/navbar";
import { CartDrawer } from "@/components/layout/cart-drawer";
import { Footer } from "@/components/layout/footer";
import { BRAND } from "@/lib/brand";

const playfair = Playfair_Display({
  subsets: ["latin"],
  weight: ["500", "600", "700"],
  variable: "--font-playfair",
  display: "swap",
});

const inter = Inter({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-inter",
  display: "swap",
});

const newsreader = Newsreader({
  subsets: ["latin"],
  weight: ["400", "500", "600"],
  variable: "--font-newsreader",
  display: "swap",
});

export const metadata: Metadata = {
  metadataBase: new URL(BRAND.siteUrl),
  title: {
    default: `${BRAND.shortName} | Pathology & Medical Books by ${BRAND.doctor.name}`,
    template: `%s | ${BRAND.shortName}`,
  },
  description:
    "Official medical and educational digital publishing platform of Dr. Siva Kumar (MBBS, MD Pathology, Professor of Pathology, 14 Years Teaching Experience). Explore pathology manuals, clinical reference textbooks, and study resources on pathologyprasuna.com for the JSS reader app.",
  keywords: [
    "Knowledge of Quantum Medicine",
    "Pathology Prasuna",
    "pathologyprasuna.com",
    "Dr. Siva Kumar",
    "Dr. Siva Kumar Pathology",
    "MBBS MD Pathology books",
    "Pathology digital textbooks India",
    "Diagnostic Cytopathology Handbook",
    "Systemic Histopathology Practical Manual",
    "Clinical Hematology Marrow Correlation",
    "JSS Reader App",
    "medical education ebooks",
  ],
  authors: [{ name: `${BRAND.doctor.name}, ${BRAND.doctor.qualifications}`, url: `${BRAND.siteUrl}/about` }],
  creator: BRAND.doctor.name,
  publisher: BRAND.shortName,
  category: "Medical Education",
  alternates: {
    canonical: "/",
  },
  openGraph: {
    type: "website",
    locale: "en_IN",
    url: BRAND.siteUrl,
    siteName: BRAND.shortName,
    title: `${BRAND.shortName} — ${BRAND.tagline}`,
    description: BRAND.description,
    images: [
      {
        url: BRAND.logo.primary,
        width: 512,
        height: 512,
        alt: BRAND.logo.alt,
      },
      {
        url: BRAND.doctor.portrait,
        width: 800,
        height: 960,
        alt: BRAND.doctor.portraitAlt,
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: `${BRAND.shortName} — ${BRAND.tagline}`,
    description: BRAND.description,
    images: [BRAND.logo.primary],
  },
  robots: {
    index: true,
    follow: true,
    googleBot: {
      index: true,
      follow: true,
      "max-video-preview": -1,
      "max-image-preview": "large",
      "max-snippet": -1,
    },
  },
  verification: process.env.NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION
    ? { google: process.env.NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION }
    : undefined,
};

const THEME_INIT_SCRIPT = `
(function() {
  try {
    var saved = localStorage.getItem('kqm-theme-preference');
    if (saved === 'dark') {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  } catch (e) {}
})();
`;

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  const organizationJsonLd = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "EducationalOrganization",
        "@id": `${BRAND.siteUrl}/#organization`,
        name: BRAND.shortName,
        alternateName: ["Pathology Prasuna", "KQM Publishing", BRAND.name],
        url: BRAND.siteUrl,
        logo: {
          "@type": "ImageObject",
          url: `${BRAND.siteUrl}${BRAND.logo.primary}`,
        },
        founder: { "@id": `${BRAND.siteUrl}/#dr-siva-kumar` },
        contactPoint: {
          "@type": "ContactPoint",
          contactType: "customer support",
          email: BRAND.supportEmail,
          availableLanguage: ["English"],
        },
      },
      {
        "@type": "Person",
        "@id": `${BRAND.siteUrl}/#dr-siva-kumar`,
        name: BRAND.doctor.name,
        honorificSuffix: BRAND.doctor.qualifications,
        jobTitle: BRAND.doctor.designation,
        description: `${BRAND.doctor.qualifications}, ${BRAND.doctor.designation} with ${BRAND.doctor.teachingExperience}.`,
        image: `${BRAND.siteUrl}${BRAND.doctor.portrait}`,
        url: `${BRAND.siteUrl}/about`,
        worksFor: { "@id": `${BRAND.siteUrl}/#organization` },
      },
      {
        "@type": "WebSite",
        "@id": `${BRAND.siteUrl}/#website`,
        url: BRAND.siteUrl,
        name: BRAND.shortName,
        publisher: { "@id": `${BRAND.siteUrl}/#organization` },
        potentialAction: {
          "@type": "SearchAction",
          target: `${BRAND.siteUrl}/books?q={search_term_string}`,
          "query-input": "required name=search_term_string",
        },
      },
      {
        "@type": "MobileApplication",
        name: `${BRAND.mobileAppName} — ${BRAND.shortName} Reader`,
        operatingSystem: "Android",
        applicationCategory: "EducationalApplication",
        url: `${BRAND.siteUrl}/#jss-app`,
        publisher: { "@id": `${BRAND.siteUrl}/#organization` },
      },
    ],
  };

  return (
    <html
      lang="en"
      suppressHydrationWarning
      className={`${playfair.variable} ${inter.variable} ${newsreader.variable} h-full`}
    >
      <head>
        <script dangerouslySetInnerHTML={{ __html: THEME_INIT_SCRIPT }} />
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(organizationJsonLd) }}
        />
      </head>
      <body className="min-h-full flex flex-col bg-canvas text-ink">
        <ThemeProvider>
          <CartProvider>
            <Navbar />
            <main className="flex-1">{children}</main>
            <Footer />
            <CartDrawer />
          </CartProvider>
        </ThemeProvider>
      </body>
    </html>
  );
}
