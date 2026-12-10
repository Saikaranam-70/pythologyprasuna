import Link from "next/link";
import { ArrowRight, Layers, Microscope, Stethoscope, BookMarked, GraduationCap } from "lucide-react";
import type { BookCategory } from "@/lib/types/publishing";
import { Badge } from "@/components/ui/badge";

function CategoryIcon({ slug }: { slug: string }) {
  const s = slug.toLowerCase();
  if (s.includes("patholog")) return <Microscope className="h-5 w-5" />;
  if (s.includes("clinic")) return <Stethoscope className="h-5 w-5" />;
  if (s.includes("ref")) return <BookMarked className="h-5 w-5" />;
  if (s.includes("med") || s.includes("edu")) return <GraduationCap className="h-5 w-5" />;
  return <Layers className="h-5 w-5" />;
}

export function CategoryCard({ category }: { category: BookCategory }) {
  return (
    <Link
      href={`/books?category=${encodeURIComponent(category.slug)}`}
      className="group flex flex-col justify-between rounded-2xl border border-line bg-surface p-6 shadow-card transition-all duration-200 hover:border-gold/60 hover:-translate-y-0.5 hover:shadow-lg"
    >
      <div>
        <div className="flex items-center justify-between gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl border border-gold/30 bg-subtle text-crimson transition-colors group-hover:bg-crimson group-hover:text-white group-hover:border-crimson">
            <CategoryIcon slug={category.slug} />
          </div>
          <Badge variant="gold">
            {category.publishedBookCount} {category.publishedBookCount === 1 ? "Title" : "Titles"}
          </Badge>
        </div>

        <h3 className="mt-5 font-serif text-xl font-bold text-ink group-hover:text-crimson transition-colors">
          {category.name}
        </h3>

        {category.description && (
          <p className="mt-2 text-sm leading-relaxed text-ink-muted line-clamp-2">
            {category.description}
          </p>
        )}
      </div>

      <span className="mt-5 pt-4 border-t border-line inline-flex items-center gap-1.5 text-xs font-semibold text-crimson">
        <span>Explore Category</span>
        <ArrowRight className="h-3.5 w-3.5 transition-transform group-hover:translate-x-0.5" />
      </span>
    </Link>
  );
}
