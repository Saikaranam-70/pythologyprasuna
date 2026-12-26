"use client";

import React, { useState } from "react";
import Link from "next/link";
import { motion, AnimatePresence } from "framer-motion";
import {
  ChevronDown,
  Smartphone,
  User,
  Sun,
  Moon,
  BookOpen,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

interface NavDropdownItem {
  label: string;
  href: string;
}

interface MobileNavigationProps {
  open: boolean;
  pathname: string;
  theme: "light" | "dark";
  onToggleTheme: () => void;
  onClose: () => void;
  booksItems: NavDropdownItem[];
  categoryItems: NavDropdownItem[];
}

export function MobileNavigation({
  open,
  pathname,
  theme,
  onToggleTheme,
  onClose,
  booksItems,
  categoryItems,
}: MobileNavigationProps) {
  const [booksExpanded, setBooksExpanded] = useState(false);
  const [categoriesExpanded, setCategoriesExpanded] = useState(false);

  const isActive = (href: string) =>
    href === "/" ? pathname === "/" : pathname.startsWith(href);

  return (
    <AnimatePresence>
      {open && (
        <motion.nav
          initial={{ opacity: 0, height: 0 }}
          animate={{ opacity: 1, height: "auto" }}
          exit={{ opacity: 0, height: 0 }}
          transition={{ duration: 0.22 }}
          aria-label="Mobile Navigation"
          className="lg:hidden overflow-hidden border-t border-blue-400/20 bg-[#06102B]/98 backdrop-blur-xl text-white"
        >
          <div className="px-4 py-4 space-y-1.5 max-h-[78vh] overflow-y-auto">
            <Link
              href="/"
              onClick={onClose}
              className={cn(
                "flex items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors",
                isActive("/")
                  ? "bg-gradient-to-r from-[#2258CA] to-[#173E94] text-white border border-cyan-300/35 font-semibold"
                  : "text-white/85 hover:bg-white/8 hover:text-white"
              )}
            >
              <span>Home</span>
            </Link>

            <Link
              href="/about"
              onClick={onClose}
              className={cn(
                "flex items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors",
                isActive("/about")
                  ? "bg-gradient-to-r from-[#2258CA] to-[#173E94] text-white border border-cyan-300/35 font-semibold"
                  : "text-white/85 hover:bg-white/8 hover:text-white"
              )}
            >
              <span>About Dr. Siva Kumar</span>
            </Link>

            {/* Expandable Books */}
            <div>
              <button
                type="button"
                onClick={() => setBooksExpanded((p) => !p)}
                aria-expanded={booksExpanded}
                className={cn(
                  "flex w-full items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors cursor-pointer",
                  isActive("/books")
                    ? "bg-blue-500/20 text-cyan-200 font-semibold"
                    : "text-white/85 hover:bg-white/8 hover:text-white"
                )}
              >
                <span className="inline-flex items-center gap-2">
                  <BookOpen className="h-4 w-4 text-[#F5C542]" />
                  Books
                </span>
                <ChevronDown
                  className={cn(
                    "h-4 w-4 transition-transform duration-200",
                    booksExpanded && "rotate-180"
                  )}
                />
              </button>
              {booksExpanded && (
                <div className="mt-1 ml-4 pl-3 border-l border-blue-400/25 space-y-1">
                  {booksItems.map((item) => (
                    <Link
                      key={item.href}
                      href={item.href}
                      onClick={onClose}
                      className="block rounded-md px-3 py-2 text-xs font-medium text-[#C5D5F5] hover:bg-white/8 hover:text-white"
                    >
                      {item.label}
                    </Link>
                  ))}
                </div>
              )}
            </div>

            {/* Expandable Categories */}
            <div>
              <button
                type="button"
                onClick={() => setCategoriesExpanded((p) => !p)}
                aria-expanded={categoriesExpanded}
                className={cn(
                  "flex w-full items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors cursor-pointer",
                  isActive("/categories")
                    ? "bg-blue-500/20 text-cyan-200 font-semibold"
                    : "text-white/85 hover:bg-white/8 hover:text-white"
                )}
              >
                <span>Categories</span>
                <ChevronDown
                  className={cn(
                    "h-4 w-4 transition-transform duration-200",
                    categoriesExpanded && "rotate-180"
                  )}
                />
              </button>
              {categoriesExpanded && (
                <div className="mt-1 ml-4 pl-3 border-l border-blue-400/25 space-y-1">
                  {categoryItems.map((item) => (
                    <Link
                      key={item.href}
                      href={item.href}
                      onClick={onClose}
                      className="block rounded-md px-3 py-2 text-xs font-medium text-[#C5D5F5] hover:bg-white/8 hover:text-white"
                    >
                      {item.label}
                    </Link>
                  ))}
                </div>
              )}
            </div>

            <Link
              href="/bestsellers"
              onClick={onClose}
              className={cn(
                "flex items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors",
                isActive("/bestsellers")
                  ? "bg-gradient-to-r from-[#2258CA] to-[#173E94] text-white border border-cyan-300/35 font-semibold"
                  : "text-white/85 hover:bg-white/8 hover:text-white"
              )}
            >
              <span>Bestsellers</span>
            </Link>

            <Link
              href="/new-releases"
              onClick={onClose}
              className={cn(
                "flex items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors",
                isActive("/new-releases")
                  ? "bg-gradient-to-r from-[#2258CA] to-[#173E94] text-white border border-cyan-300/35 font-semibold"
                  : "text-white/85 hover:bg-white/8 hover:text-white"
              )}
            >
              <span>New Releases</span>
            </Link>

            <Link
              href="/contact"
              onClick={onClose}
              className={cn(
                "flex items-center justify-between rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors",
                isActive("/contact")
                  ? "bg-gradient-to-r from-[#2258CA] to-[#173E94] text-white border border-cyan-300/35 font-semibold"
                  : "text-white/85 hover:bg-white/8 hover:text-white"
              )}
            >
              <span>Contact</span>
            </Link>

            <div className="pt-3 mt-2 border-t border-white/10 space-y-2.5">
              <a
                href={BRAND.androidApp.downloadUrl}
                download={BRAND.androidApp.isPlayStoreLive ? undefined : BRAND.androidApp.fileName}
                target={BRAND.androidApp.isPlayStoreLive ? "_blank" : undefined}
                rel={BRAND.androidApp.isPlayStoreLive ? "noopener noreferrer" : undefined}
                onClick={onClose}
                className="w-full inline-flex items-center justify-center gap-2 rounded-full bg-gradient-to-r from-[#FF2A5E] via-[#E11D5A] to-[#C8114A] px-4 py-2.5 text-xs font-semibold text-white shadow-[0_0_18px_rgba(244,36,87,0.5)]"
              >
                <Smartphone className="h-3.5 w-3.5" />{" "}
                {BRAND.androidApp.isPlayStoreLive
                  ? `Get ${BRAND.mobileAppName} App`
                  : `Download ${BRAND.mobileAppName} Android APK`}
              </a>

              <div className="grid grid-cols-2 gap-2">
                <Link
                  href="/account"
                  onClick={onClose}
                  className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-white/15 bg-white/5 px-3 py-2 text-xs font-medium text-white/90 hover:bg-white/10"
                >
                  <User className="h-3.5 w-3.5" /> Reader Account
                </Link>
                <button
                  type="button"
                  onClick={onToggleTheme}
                  className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-white/15 bg-white/5 px-3 py-2 text-xs font-medium text-white/90 hover:bg-white/10 cursor-pointer"
                >
                  {theme === "light" ? (
                    <>
                      <Moon className="h-3.5 w-3.5 text-[#F5C542]" /> Dark Theme
                    </>
                  ) : (
                    <>
                      <Sun className="h-3.5 w-3.5 text-[#F5C542]" /> Light Theme
                    </>
                  )}
                </button>
              </div>
            </div>
          </div>
        </motion.nav>
      )}
    </AnimatePresence>
  );
}
