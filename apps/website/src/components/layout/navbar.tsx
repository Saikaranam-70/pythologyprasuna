"use client";

import React, { useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  Search,
  Smartphone,
  Sun,
  Moon,
  Menu,
  X,
  Sparkles,
} from "lucide-react";
import { motion, AnimatePresence } from "framer-motion";
import { BrandLogo } from "./brand-logo";
import { useTheme } from "@/components/providers/theme-provider";
import { cn } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

const NAV_LINKS = [
  { href: "/", label: "Home" },
  { href: "/about", label: "About" },
  { href: "/books", label: "Books" },
  { href: "/categories", label: "Categories" },
  { href: "/bestsellers", label: "Bestsellers" },
  { href: "/new-releases", label: "New Releases" },
  { href: "/contact", label: "Contact" },
];

export function Navbar() {
  const pathname = usePathname();
  const router = useRouter();
  const { theme, toggleTheme } = useTheme();
  const [bannerVisible, setBannerVisible] = useState(true);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = searchQuery.trim();
    setSearchOpen(false);
    setMobileOpen(false);
    router.push(trimmed ? `/search?q=${encodeURIComponent(trimmed)}` : "/books");
  };

  return (
    <header className="sticky top-0 z-40 w-full overflow-x-clip border-b border-line bg-surface/95 backdrop-blur-md shadow-[0_1px_10px_rgba(16,30,52,0.04)]">
      {/* Announcement Bar */}
      {bannerVisible && (
        <div className="relative w-full bg-navy text-[#EAE5DB] py-1.5 pl-3 pr-9 sm:px-10 text-center text-[11px] sm:text-xs font-medium tracking-wide">
          <div className="mx-auto flex max-w-7xl items-center justify-center gap-2">
            <Sparkles className="h-3.5 w-3.5 shrink-0 text-gold-soft hidden sm:inline" />
            <span className="truncate">
              Official Publishing House of{" "}
              <strong className="font-semibold text-white">{BRAND.doctor.name}</strong> (
              {BRAND.doctor.qualifications}) &bull; Read seamlessly on the{" "}
              <Link
                href="/#jss-app"
                className="font-semibold text-gold-soft underline-offset-2 hover:underline"
              >
                {BRAND.mobileAppName} App
              </Link>
            </span>
          </div>
          <button
            type="button"
            onClick={() => setBannerVisible(false)}
            aria-label="Dismiss announcement"
            className="absolute right-3 top-1/2 -translate-y-1/2 rounded p-1 text-white/60 hover:bg-white/10 hover:text-white transition-colors cursor-pointer"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      )}

      {/* Main Header Row — fixed uniform height with zero overflow on narrow phones */}
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-2 sm:gap-3 px-3 sm:px-6 lg:px-8">
        <div className="min-w-0 flex-1 lg:flex-none flex items-center">
          <BrandLogo variant="horizontal" />
        </div>

        {/* Desktop Nav */}
        <nav aria-label="Primary Navigation" className="hidden lg:flex h-16 items-center gap-0.5 xl:gap-1">
          {NAV_LINKS.map((link) => {
            const active =
              link.href === "/" ? pathname === "/" : pathname.startsWith(link.href);
            return (
              <Link
                key={link.href}
                href={link.href}
                className={cn(
                  "relative inline-flex h-16 items-center px-2.5 xl:px-3 text-[13px] font-medium transition-colors whitespace-nowrap",
                  active
                    ? "text-crimson font-semibold"
                    : "text-ink-secondary hover:text-ink"
                )}
              >
                {link.label}
                {active && (
                  <motion.span
                    layoutId="nav-active-underline"
                    className="absolute inset-x-2.5 bottom-0 h-[2.5px] rounded-t-full bg-crimson"
                    transition={{ type: "spring", stiffness: 380, damping: 32 }}
                  />
                )}
              </Link>
            );
          })}
        </nav>

        {/* Actions */}
        <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
          <button
            type="button"
            onClick={() => setSearchOpen((prev) => !prev)}
            aria-label="Search books"
            aria-expanded={searchOpen}
            className={cn(
              "inline-flex h-8 w-8 sm:h-9 sm:w-9 items-center justify-center rounded-lg border transition-colors cursor-pointer",
              searchOpen
                ? "border-crimson/40 bg-crimson/10 text-crimson"
                : "border-line bg-canvas text-ink-secondary hover:border-gold/60 hover:text-ink"
            )}
          >
            <Search className="h-4 w-4" />
          </button>

          <Link
            href="/#jss-app"
            className="hidden sm:inline-flex h-9 items-center gap-1.5 rounded-lg bg-crimson px-3.5 text-xs font-semibold text-white shadow-xs hover:bg-crimson-hover transition-colors whitespace-nowrap"
          >
            <Smartphone className="h-3.5 w-3.5" /> Get {BRAND.mobileAppName} App
          </Link>

          <button
            type="button"
            onClick={toggleTheme}
            aria-label={theme === "light" ? "Switch to dark theme" : "Switch to light theme"}
            className="inline-flex h-8 sm:h-9 items-center gap-1 sm:gap-1.5 rounded-lg border border-line bg-canvas px-2 sm:px-2.5 text-ink-secondary hover:border-gold/60 transition-colors cursor-pointer"
          >
            <Sun
              className={cn(
                "h-3.5 w-3.5 transition-colors",
                theme === "light" ? "text-gold" : "text-ink-muted/60"
              )}
            />
            <span className="h-3.5 w-[1px] bg-line" />
            <Moon
              className={cn(
                "h-3.5 w-3.5 transition-colors",
                theme === "dark" ? "text-gold-soft" : "text-ink-muted/60"
              )}
            />
          </button>

          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-label={mobileOpen ? "Close menu" : "Open menu"}
            aria-expanded={mobileOpen}
            className="lg:hidden inline-flex h-8 w-8 sm:h-9 sm:w-9 items-center justify-center rounded-lg border border-line bg-canvas text-ink hover:bg-subtle cursor-pointer"
          >
            {mobileOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
          </button>
        </div>
      </div>

      {/* Expandable Search Drawer */}
      <AnimatePresence>
        {searchOpen && (
          <motion.div
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: "auto" }}
            exit={{ opacity: 0, height: 0 }}
            transition={{ duration: 0.2 }}
            className="overflow-hidden border-t border-line bg-subtle/40"
          >
            <form
              onSubmit={handleSearchSubmit}
              className="mx-auto flex max-w-3xl items-center gap-2 px-4 py-3 sm:px-6 lg:px-8"
            >
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-muted" />
                <input
                  type="search"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search books, pathology topics, ISBN, or Dr. Siva Kumar publications..."
                  autoFocus
                  className="h-10 w-full rounded-lg border border-line-strong bg-surface pl-10 pr-4 text-sm text-ink placeholder:text-ink-muted focus:border-gold focus:outline-none focus:ring-2 focus:ring-gold/25"
                />
              </div>
              <button
                type="submit"
                className="h-10 rounded-lg bg-crimson px-5 text-sm font-semibold text-white hover:bg-crimson-hover transition-colors cursor-pointer"
              >
                Search
              </button>
            </form>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Mobile Drawer */}
      <AnimatePresence>
        {mobileOpen && (
          <motion.nav
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: "auto" }}
            exit={{ opacity: 0, height: 0 }}
            transition={{ duration: 0.22 }}
            aria-label="Mobile Navigation"
            className="lg:hidden overflow-hidden border-t border-line bg-surface"
          >
            <div className="px-4 py-3 space-y-1">
              {NAV_LINKS.map((link) => {
                const active =
                  link.href === "/" ? pathname === "/" : pathname.startsWith(link.href);
                return (
                  <Link
                    key={link.href}
                    href={link.href}
                    onClick={() => setMobileOpen(false)}
                    className={cn(
                      "flex items-center justify-between rounded-lg px-3.5 py-2 text-sm font-medium transition-colors",
                      active
                        ? "bg-crimson/10 text-crimson font-semibold"
                        : "text-ink-secondary hover:bg-subtle hover:text-ink"
                    )}
                  >
                    <span>{link.label}</span>
                    {active && <span className="h-1.5 w-1.5 rounded-full bg-crimson" />}
                  </Link>
                );
              })}
              <div className="pt-2.5 mt-1.5 border-t border-line">
                <Link
                  href="/#jss-app"
                  onClick={() => setMobileOpen(false)}
                  className="w-full inline-flex items-center justify-center gap-1.5 rounded-lg bg-crimson px-4 py-2.5 text-xs font-semibold text-white"
                >
                  <Smartphone className="h-3.5 w-3.5" /> Get {BRAND.mobileAppName} App
                </Link>
              </div>
            </div>
          </motion.nav>
        )}
      </AnimatePresence>
    </header>
  );
}
