import Link from "next/link";
import Image from "next/image";
import { BookOpen, ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { BRAND } from "@/lib/brand";

export default function NotFound() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-20 sm:py-28">
      <Card className="p-8 sm:p-12 text-center space-y-5 border-gold/35">
        <div className="mx-auto relative h-16 w-16 overflow-hidden rounded-full border-2 border-gold/50 bg-white p-1 shadow-sm">
          <Image
            src={BRAND.logo.compact}
            alt={BRAND.logo.alt}
            fill
            sizes="64px"
            className="object-contain"
          />
        </div>
        <span className="block text-[11px] font-bold uppercase tracking-[0.2em] text-crimson">
          Error 404
        </span>
        <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink">
          Page Not Found
        </h1>
        <p className="font-reading text-base text-ink-secondary">
          The requested publication or page could not be located in the {BRAND.shortName} archive.
        </p>
        <div className="flex flex-wrap justify-center gap-3 pt-2">
          <Link href="/">
            <Button variant="primary" size="md">
              Return Home <ArrowRight className="h-4 w-4" />
            </Button>
          </Link>
          <Link href="/books">
            <Button variant="outline" size="md">
              <BookOpen className="h-4 w-4" /> Explore Books
            </Button>
          </Link>
        </div>
      </Card>
    </div>
  );
}
