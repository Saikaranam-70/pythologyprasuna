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
    default: `${BRAND.shortName} | Educational Medical Publishing by ${BRAND.doctor.name}`,
    template: `%s | ${BRAND.shortName}`,
  },
  description: BRAND.description,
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
  },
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
    "@type": "Organization",
    name: BRAND.shortName,
    url: BRAND.siteUrl,
    logo: `${BRAND.siteUrl}${BRAND.logo.primary}`,
    founder: {
      "@type": "Person",
      name: BRAND.doctor.name,
      jobTitle: BRAND.doctor.designation,
      description: `${BRAND.doctor.qualifications}, ${BRAND.doctor.teachingExperience}`,
    },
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
