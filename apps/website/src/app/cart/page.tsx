import Link from "next/link";
import { Smartphone, BookOpen, ArrowRight } from "lucide-react";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { BRAND } from "@/lib/brand";

export default function AppOnlyCartNotice() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-16 sm:px-6 sm:py-24">
      <Card className="border-gold/40 bg-surface p-8 sm:p-12 text-center space-y-5 shadow-card">
        <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-2xl border border-gold/40 bg-navy text-gold-soft shadow-md">
          <Smartphone className="h-7 w-7" />
        </div>
        <Badge variant="gold" className="mx-auto">
          {BRAND.mobileAppName} Mobile Exclusive
        </Badge>
        <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
          Purchases Happen Inside the {BRAND.mobileAppName} App
        </h1>
        <p className="font-reading text-base leading-relaxed text-ink-secondary">
          {BRAND.domain} showcases academic publications from {BRAND.shortName}. Sign in to the{" "}
          <strong className="text-ink">{BRAND.mobileAppName}</strong> mobile app on Android or iOS to purchase books and access your reader library.
        </p>
        <div className="pt-3 flex flex-wrap justify-center gap-3">
          <Link href="/books">
            <Button variant="primary" size="md">
              <BookOpen className="h-4 w-4" /> Explore Books <ArrowRight className="h-4 w-4" />
            </Button>
          </Link>
          <Link href="/about">
            <Button variant="outline" size="md">
              About {BRAND.doctor.name}
            </Button>
          </Link>
        </div>
      </Card>
    </div>
  );
}
