"use client";

import React, { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  Search,
  Smartphone,
  Menu,
  X,
  Home,
  ChevronDown,
  ShoppingBag,
  Sun,
  Moon,
} from "lucide-react";
import { motion, AnimatePresence } from "framer-motion";
import { AnnouncementBar } from "./announcement-bar";
import { BrandLogo } from "./brand-logo";
import { MobileNavigation } from "./mobile-navigation";
import { useTheme } from "@/components/providers/theme-provider";
import { useCart } from "@/components/providers/cart-provider";
import { cn } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

const BOOKS_DROPDOWN = [
  { label: "Explore All Books", href: "/books" },
  { label: "Featured Catalog", href: "/books?sort=featured" },
  { label: "Bestselling Editions", href: "/bestsellers" },
  { label: "Latest New Releases", href: "/new-releases" },
  { label: "Search Catalog", href: "/search" },
];

const CATEGORIES_DROPDOWN = [
  { label: "All Subject Categories", href: "/categories" },
  { label: "Pathology", href: "/books?category=pathology" },
  { label: "Medical Education", href: "/books?category=medical-education" },
  { label: "Clinical Education", href: "/books?category=clinical-education" },
  { label: "Reference Books", href: "/books?category=reference-books" },
];

export function Navbar() {
  const pathname = usePathname();
  const router = useRouter();
  const { theme, toggleTheme } = useTheme();
  const { items: cartItems, setDrawerOpen } = useCart();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const [openDropdown, setOpenDropdown] = useState<"books" | "categories" | null>(
    null
  );
  const navRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const onOutsideClick = (e: MouseEvent) => {
      if (navRef.current && !navRef.current.contains(e.target as Node)) {
        setOpenDropdown(null);
      }
    };
    const onEscape = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setOpenDropdown(null);
        setSearchOpen(false);
      }
    };
    document.addEventListener("mousedown", onOutsideClick);
    document.addEventListener("keydown", onEscape);
    return () => {
      document.removeEventListener("mousedown", onOutsideClick);
      document.removeEventListener("keydown", onEscape);
    };
  }, []);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = searchQuery.trim();
    setSearchOpen(false);
    setMobileOpen(false);
    router.push(trimmed ? `/search?q=${encodeURIComponent(trimmed)}` : "/books");
  };

  const isActive = (href: string) =>
    href === "/" ? pathname === "/" : pathname.startsWith(href);

  const navLinkClass = (active: boolean) =>
    cn(
      "inline-flex items-center gap-1 rounded-md px-2 xl:px-3 py-1.5 text-[12px] xl:text-[13px] font-medium transition-all duration-200 whitespace-nowrap",
      active
        ? "bg-gradient-to-b from-[#2663E6] to-[#1641A6] text-white font-semibold border border-cyan-300/40 shadow-[0_0_16px_rgba(37,99,235,0.55)]"
        : "text-[#D4E0F7] hover:text-white hover:bg-white/8"
    );

  return (
    <header className="sticky top-0 z-50 w-full border-b border-blue-400/20 bg-[#050D27]/95 backdrop-blur-xl shadow-[0_6px_28px_rgba(3,10,36,0.55),0_1px_0_rgba(56,189,248,0.18)]">
      <AnnouncementBar />

      {/* Main Navigation Row */}
      <div
        ref={navRef}
        className="mx-auto flex h-[66px] max-w-[1380px] items-center justify-between gap-3 px-3 sm:px-6 lg:px-8"
      >
        {/* Left Brand Logo + Subtitle */}
        <div className="min-w-0 flex-1 lg:flex-none flex items-center">
          <BrandLogo
            variant="horizontal"
            tone="onDark"
            subtitleText="MEDICAL BOOKS • LEARNING RESOURCES • PATHOLOGY SERIES"
          />
        </div>

        {/* Desktop Links + Dropdowns */}
        <nav
          aria-label="Primary Navigation"
          className="hidden lg:flex items-center gap-0.5 xl:gap-1"
        >
          <Link href="/" className={navLinkClass(isActive("/"))}>
            <Home className="h-3.5 w-3.5 opacity-90" />
            <span>Home</span>
          </Link>

          <Link href="/about" className={navLinkClass(isActive("/about"))}>
            About
          </Link>

          {/* Books Dropdown */}
          <div
            className="relative"
            onMouseEnter={() => setOpenDropdown("books")}
            onMouseLeave={() => setOpenDropdown(null)}
          >
            <button
              type="button"
              onClick={() =>
                setOpenDropdown((prev) => (prev === "books" ? null : "books"))
              }
              aria-expanded={openDropdown === "books"}
              className={cn(navLinkClass(isActive("/books")), "cursor-pointer")}
            >
              <span>Books</span>
              <ChevronDown
                className={cn(
                  "h-3.5 w-3.5 transition-transform duration-200",
                  openDropdown === "books" && "rotate-180"
                )}
              />
            </button>

            <AnimatePresence>
              {openDropdown === "books" && (
                <motion.div
                  initial={{ opacity: 0, y: 6 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: 4 }}
                  transition={{ duration: 0.16 }}
                  className="absolute left-0 top-full pt-2 w-56 z-50"
                >
                  <div className="rounded-xl border border-blue-400/25 bg-[#071336]/98 backdrop-blur-xl p-1.5 shadow-[0_16px_40px_rgba(2,8,28,0.75)]">
                    {BOOKS_DROPDOWN.map((item) => (
                      <Link
                        key={item.href}
                        href={item.href}
                        onClick={() => setOpenDropdown(null)}
                        className="block rounded-lg px-3 py-2 text-xs font-medium text-[#D5E1FA] transition-colors hover:bg-blue-500/20 hover:text-white"
                      >
                        {item.label}
                      </Link>
                    ))}
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>

          {/* Categories Dropdown */}
          <div
            className="relative"
            onMouseEnter={() => setOpenDropdown("categories")}
            onMouseLeave={() => setOpenDropdown(null)}
          >
            <button
              type="button"
              onClick={() =>
                setOpenDropdown((prev) =>
                  prev === "categories" ? null : "categories"
                )
              }
              aria-expanded={openDropdown === "categories"}
              className={cn(
                navLinkClass(isActive("/categories")),
                "cursor-pointer"
              )}
            >
              <span>Categories</span>
              <ChevronDown
                className={cn(
                  "h-3.5 w-3.5 transition-transform duration-200",
                  openDropdown === "categories" && "rotate-180"
                )}
              />
            </button>

            <AnimatePresence>
              {openDropdown === "categories" && (
                <motion.div
                  initial={{ opacity: 0, y: 6 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: 4 }}
                  transition={{ duration: 0.16 }}
                  className="absolute left-0 top-full pt-2 w-56 z-50"
                >
                  <div className="rounded-xl border border-blue-400/25 bg-[#071336]/98 backdrop-blur-xl p-1.5 shadow-[0_16px_40px_rgba(2,8,28,0.75)]">
                    {CATEGORIES_DROPDOWN.map((item) => (
                      <Link
                        key={item.href}
                        href={item.href}
                        onClick={() => setOpenDropdown(null)}
                        className="block rounded-lg px-3 py-2 text-xs font-medium text-[#D5E1FA] transition-colors hover:bg-blue-500/20 hover:text-white"
                      >
                        {item.label}
                      </Link>
                    ))}
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>

          <Link
            href="/bestsellers"
            className={navLinkClass(isActive("/bestsellers"))}
          >
            Bestsellers
          </Link>

          <Link
            href="/new-releases"
            className={navLinkClass(isActive("/new-releases"))}
          >
            New Releases
          </Link>

          <Link href="/contact" className={navLinkClass(isActive("/contact"))}>
            Contact
          </Link>
        </nav>

        {/* Right Actions: Search, Glowing Pink Get JSS App, Dark/Light Theme Toggle */}
        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={() => setSearchOpen((prev) => !prev)}
            aria-label="Search books"
            aria-expanded={searchOpen}
            className={cn(
              "inline-flex h-9 w-9 items-center justify-center rounded-full border transition-colors cursor-pointer",
              searchOpen
                ? "border-cyan-400/70 bg-blue-500/25 text-white"
                : "border-blue-300/25 bg-[#091742]/80 text-[#DAE6FF] hover:border-cyan-400/60 hover:text-white"
            )}
          >
            <Search className="h-4 w-4" />
          </button>

          <button
            type="button"
            onClick={() => setDrawerOpen(true)}
            aria-label={`Shopping cart (${cartItems.length} items)`}
            className="relative inline-flex h-9 w-9 items-center justify-center rounded-full border border-blue-300/25 bg-[#091742]/80 text-[#DAE6FF] transition-colors hover:border-cyan-400/60 hover:text-white cursor-pointer"
          >
            <ShoppingBag className="h-4 w-4" />
            {cartItems.length > 0 && (
              <span className="absolute -right-1 -top-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-[#FF2A5E] px-1 text-[10px] font-bold text-white shadow-xs">
                {cartItems.length}
              </span>
            )}
          </button>

          <a
            href={BRAND.androidApp.downloadUrl}
            download={BRAND.androidApp.isPlayStoreLive ? undefined : BRAND.androidApp.fileName}
            target={BRAND.androidApp.isPlayStoreLive ? "_blank" : undefined}
            rel={BRAND.androidApp.isPlayStoreLive ? "noopener noreferrer" : undefined}
            className="hidden sm:inline-flex h-9 items-center gap-1.5 rounded-full border border-pink-300/35 bg-gradient-to-r from-[#FF2A5E] via-[#E11D5A] to-[#C8114A] px-4 text-xs font-semibold text-white shadow-[0_0_20px_rgba(244,36,87,0.58)] transition-all duration-200 hover:shadow-[0_0_26px_rgba(244,36,87,0.82)] hover:brightness-110 whitespace-nowrap"
          >
            <Smartphone className="h-3.5 w-3.5" />
            <span>
              {BRAND.androidApp.isPlayStoreLive
                ? `Get ${BRAND.mobileAppName} App`
                : `Download ${BRAND.mobileAppName} APK`}
            </span>
          </a>

          <button
            type="button"
            onClick={toggleTheme}
            aria-label={theme === "light" ? "Switch to dark theme" : "Switch to light theme"}
            title={theme === "light" ? "Switch to dark theme" : "Switch to light theme"}
            className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-blue-300/25 bg-[#091742]/80 text-[#F5C542] transition-colors hover:border-cyan-400/60 hover:text-[#FFE388] cursor-pointer"
          >
            {theme === "dark" ? (
              <Sun className="h-4 w-4" />
            ) : (
              <Moon className="h-4 w-4" />
            )}
          </button>

          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-label={mobileOpen ? "Close menu" : "Open menu"}
            aria-expanded={mobileOpen}
            className="lg:hidden inline-flex h-9 w-9 items-center justify-center rounded-full border border-blue-300/25 bg-[#091742]/85 text-white hover:border-cyan-400/60 cursor-pointer"
          >
            {mobileOpen ? (
              <X className="h-4 w-4" />
            ) : (
              <Menu className="h-4 w-4" />
            )}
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
            className="overflow-hidden border-t border-blue-400/20 bg-[#061133]/95"
          >
            <form
              onSubmit={handleSearchSubmit}
              className="mx-auto flex max-w-3xl items-center gap-2 px-4 py-3 sm:px-6 lg:px-8"
            >
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#8CA6D9]" />
                <input
                  type="search"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search medical books, pathology topics, ISBN..."
                  autoFocus
                  className="h-10 w-full rounded-full border border-blue-400/30 bg-[#0B1C4A] pl-10 pr-4 text-sm text-white placeholder:text-[#8CA6D9] focus:border-cyan-400 focus:outline-none focus:ring-2 focus:ring-cyan-400/25"
                />
              </div>
              <button
                type="submit"
                className="h-10 rounded-full bg-gradient-to-r from-[#FF2A5E] to-[#C8114A] px-5 text-sm font-semibold text-white shadow-[0_0_14px_rgba(244,36,87,0.45)] hover:brightness-110 transition-all cursor-pointer"
              >
                Search
              </button>
            </form>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Mobile Navigation Drawer */}
      <MobileNavigation
        open={mobileOpen}
        pathname={pathname}
        theme={theme}
        onToggleTheme={toggleTheme}
        onClose={() => setMobileOpen(false)}
        booksItems={BOOKS_DROPDOWN}
        categoryItems={CATEGORIES_DROPDOWN}
      />
    </header>
  );
}
