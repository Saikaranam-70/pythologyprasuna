import type { Metadata } from "next";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Contact Publisher",
  description: `Contact ${BRAND.shortName} and ${BRAND.doctor.name}'s publishing team for educational book inquiries, JSS app assistance, and support.`,
  alternates: { canonical: "/contact" },
  openGraph: {
    title: `Contact ${BRAND.shortName}`,
    description: `Reach ${BRAND.supportEmail} for book catalog, academic edition, and JSS mobile app questions.`,
    url: `${BRAND.siteUrl}/contact`,
  },
};

export default function ContactLayout({ children }: { children: React.ReactNode }) {
  return children;
}
