"use client";

import React, { useMemo, useState } from "react";
import Image from "next/image";
import {
  ArrowLeft,
  Bell,
  Bookmark,
  BookOpen,
  CheckCircle2,
  Compass,
  FileText,
  Heart,
  Home,
  Library,
  Lock,
  Mail,
  Monitor,
  Moon,
  RefreshCw,
  Search,
  Settings,
  Shield,
  SlidersHorizontal,
  Smartphone,
  Star,
  Sun,
  Tablet,
  User,
} from "lucide-react";
import type { Book, BookCategory } from "@/lib/types/publishing";
import { BookCoverVisual } from "@/components/catalog/book-cover-visual";
import { BRAND } from "@/lib/brand";
import { cn } from "@/lib/utils";

type ScreenKey =
  | "onboarding"
  | "login"
  | "otp"
  | "home"
  | "explore"
  | "book_details"
  | "library"
  | "reader"
  | "notifications"
  | "profile";

type DevicePreset = "phone" | "tablet7" | "tablet10";

const DEVICE_SPECS: Record<
  DevicePreset,
  { label: string; badge: string; widthPx: number; heightPx: number; bezelRadius: string }
> = {
  phone: {
    label: "Phone",
    badge: "9:16 Portrait (Play Store Phone)",
    widthPx: 375,
    heightPx: 760,
    bezelRadius: "rounded-[42px] border-[10px]",
  },
  tablet7: {
    label: '7" Tablet',
    badge: '10:16 Portrait (7-inch Tablet)',
    widthPx: 500,
    heightPx: 800,
    bezelRadius: "rounded-[28px] border-[12px]",
  },
  tablet10: {
    label: '10" Tablet',
    badge: '16:10 Landscape (10-inch Tablet)',
    widthPx: 820,
    heightPx: 520,
    bezelRadius: "rounded-[24px] border-[14px]",
  },
};

const SCREEN_LIST: Array<{ id: ScreenKey; label: string; group: string }> = [
  { id: "onboarding", label: "Onboarding", group: "Auth" },
  { id: "login", label: "Sign In (Email)", group: "Auth" },
  { id: "otp", label: "OTP Verification", group: "Auth" },
  { id: "home", label: "Home", group: "Core" },
  { id: "explore", label: "Explore Catalog", group: "Core" },
  { id: "book_details", label: "Book Details", group: "Core" },
  { id: "library", label: "My Library", group: "Reader" },
  { id: "reader", label: "Book Reader", group: "Reader" },
  { id: "notifications", label: "Notifications", group: "Account" },
  { id: "profile", label: "Profile & Settings", group: "Account" },
];

export function JssAppPreviewStudio({
  books,
  categories,
}: {
  books: Book[];
  categories: BookCategory[];
}) {
  const [screen, setScreen] = useState<ScreenKey>("home");
  const [device, setDevice] = useState<DevicePreset>("phone");
  const [darkApp, setDarkApp] = useState(false);
  const [cleanFrame, setCleanFrame] = useState(false);
  const [ownedMode, setOwnedMode] = useState(true);
  const [readerSurface, setReaderSurface] = useState<"DAY" | "SEPIA" | "NIGHT">("DAY");
  const [readerPage, setReaderPage] = useState(1);
  const [selectedBookId, setSelectedBookId] = useState<string>(books[0]?.id ?? "");

  const spec = DEVICE_SPECS[device];
  const isTablet = device !== "phone";
  const isLandscapeTablet = device === "tablet10";

  const activeBook = useMemo(
    () => books.find((b) => b.id === selectedBookId) ?? books[0] ?? null,
    [books, selectedBookId]
  );

  const samplePages = useMemo(() => {
    const raw = activeBook?.descriptionHtml || activeBook?.synopsis || "";
    const parts = raw
      .split(/\n{2,}/)
      .map((s) => s.trim())
      .filter(Boolean);
    if (parts.length >= 2) return parts;
    return [
      `${activeBook?.title || "General Pathology"}\n${
        activeBook?.synopsis ||
        "Structured academic medical reference authored by Dr. Siva Kumar, MBBS, MD (Pathology)."
      }`,
      "Clinical Correlation & Key Mechanisms\nHistomorphologic criteria, diagnostic pearls, and high-yield exam revision frameworks curated for medical students and residents.",
    ];
  }, [activeBook]);

  const currentPageText = samplePages[(readerPage - 1) % samplePages.length] || "";

  const appBg = darkApp ? "bg-[#0B1220] text-[#E6EEF8]" : "bg-[#F5F8FD] text-[#101E34]";
  const cardBg = darkApp
    ? "bg-[#132036] border-[#263B5E] text-[#E6EEF8]"
    : "bg-white border-[#E2E8F0] text-[#101E34]";
  const mutedText = darkApp ? "text-[#94A8C8]" : "text-[#64748B]";

  const showBottomBar = screen in { home: 1, explore: 1, library: 1, profile: 1 };

  const openBook = (book: Book) => {
    setSelectedBookId(book.id);
    setScreen("book_details");
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between border-b border-line pb-5">
        <div>
          <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
            Interactive Mobile &amp; Tablet Showcase
          </span>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink mt-1">
            {BRAND.mobileAppName} App Preview Studio — Phone, 7&quot; &amp; 10&quot; Tablet
          </h1>
          <p className="text-xs sm:text-sm text-ink-secondary mt-1 max-w-2xl">
            Switch between <strong>Phone</strong>, <strong>7&quot; Tablet</strong>, and <strong>10&quot; Tablet</strong> sizes, click through live JSS screens, and toggle{" "}
            <strong>Clean Screenshot Mode</strong> for Google Play Store captures.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={() => setDarkApp((v) => !v)}
            className="inline-flex items-center gap-1.5 rounded-full border border-line bg-surface px-3.5 py-2 text-xs font-semibold text-ink hover:border-gold cursor-pointer"
          >
            {darkApp ? <Sun className="h-3.5 w-3.5 text-gold" /> : <Moon className="h-3.5 w-3.5 text-royal" />}
            {darkApp ? "Light Mode" : "Dark Mode"}
          </button>
          <button
            type="button"
            onClick={() => setCleanFrame((v) => !v)}
            className={cn(
              "inline-flex items-center gap-1.5 rounded-full border px-3.5 py-2 text-xs font-semibold cursor-pointer transition-colors",
              cleanFrame
                ? "border-crimson bg-crimson text-white"
                : "border-line bg-surface text-ink hover:border-gold"
            )}
          >
            <Smartphone className="h-3.5 w-3.5" />
            {cleanFrame ? "Show Device Bezel" : "Clean Screenshot Mode"}
          </button>
        </div>
      </div>

      {/* Top Controls Bar when 10" Tablet is active, Side-by-Side otherwise */}
      <div className={cn("grid gap-8 items-start", isLandscapeTablet ? "grid-cols-1" : "lg:grid-cols-12")}>
        <div
          className={cn(
            "space-y-4",
            isLandscapeTablet ? "grid gap-4 sm:grid-cols-3 space-y-0" : "lg:col-span-4"
          )}
        >
          {/* 1. Device Size Switcher */}
          <div className="rounded-2xl border border-line bg-surface p-4 space-y-3 shadow-xs">
            <h2 className="text-xs font-bold uppercase tracking-wider text-ink-muted">
              1. Device Size (Play Store)
            </h2>
            <div className="grid grid-cols-3 gap-2">
              {(["phone", "tablet7", "tablet10"] as const).map((key) => {
                const active = device === key;
                const Icon = key === "phone" ? Smartphone : key === "tablet7" ? Tablet : Monitor;
                return (
                  <button
                    key={key}
                    type="button"
                    onClick={() => setDevice(key)}
                    className={cn(
                      "flex flex-col items-center justify-center gap-1 rounded-xl border px-2 py-2.5 text-center text-xs font-semibold transition-colors cursor-pointer",
                      active
                        ? "border-crimson bg-crimson/10 text-crimson"
                        : "border-line bg-canvas/50 text-ink hover:border-gold/60"
                    )}
                  >
                    <Icon className="h-4 w-4" />
                    <span>{DEVICE_SPECS[key].label}</span>
                  </button>
                );
              })}
            </div>
            <p className="text-[11px] text-ink-muted">{spec.badge}</p>
          </div>

          {/* 2. Screen Switcher */}
          <div className="rounded-2xl border border-line bg-surface p-4 space-y-3 shadow-xs">
            <h2 className="text-xs font-bold uppercase tracking-wider text-ink-muted">
              2. Choose Screen
            </h2>
            <div className="grid grid-cols-2 gap-1.5">
              {SCREEN_LIST.map((item) => {
                const active = screen === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setScreen(item.id)}
                    className={cn(
                      "flex items-center justify-between rounded-xl border px-2.5 py-2 text-left text-[11px] font-semibold transition-colors cursor-pointer",
                      active
                        ? "border-crimson bg-crimson/10 text-crimson"
                        : "border-line bg-canvas/50 text-ink hover:border-gold/60"
                    )}
                  >
                    <span className="truncate">{item.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* 3. Book & Reader State */}
          {books.length > 0 && (
            <div className="rounded-2xl border border-line bg-surface p-4 space-y-3 shadow-xs">
              <label
                htmlFor="preview-book-select"
                className="block text-xs font-bold uppercase tracking-wider text-ink-muted"
              >
                3. Preview Book &amp; State
              </label>
              <select
                id="preview-book-select"
                name="bookId"
                value={activeBook?.id ?? ""}
                onChange={(e) => setSelectedBookId(e.target.value)}
                className="w-full rounded-xl border border-line bg-canvas px-3 py-2 text-xs font-medium text-ink focus:border-royal focus:outline-none"
              >
                {books.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.title}
                  </option>
                ))}
              </select>

              {screen === "book_details" && (
                <div className="flex items-center gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => setOwnedMode(true)}
                    className={cn(
                      "flex-1 rounded-lg border px-3 py-1.5 text-xs font-semibold cursor-pointer",
                      ownedMode ? "border-success bg-success/10 text-success" : "border-line text-ink-secondary"
                    )}
                  >
                    Unlocked View
                  </button>
                  <button
                    type="button"
                    onClick={() => setOwnedMode(false)}
                    className={cn(
                      "flex-1 rounded-lg border px-3 py-1.5 text-xs font-semibold cursor-pointer",
                      !ownedMode ? "border-crimson bg-crimson/10 text-crimson" : "border-line text-ink-secondary"
                    )}
                  >
                    Not Purchased
                  </button>
                </div>
              )}

              {screen === "reader" && (
                <div className="flex items-center gap-2 pt-1">
                  {(["DAY", "SEPIA", "NIGHT"] as const).map((mode) => (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => setReaderSurface(mode)}
                      className={cn(
                        "flex-1 rounded-lg border px-2 py-1.5 text-xs font-semibold cursor-pointer",
                        readerSurface === mode
                          ? "border-crimson bg-crimson text-white"
                          : "border-line text-ink-secondary"
                      )}
                    >
                      {mode}
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>

        {/* Interactive Device Viewport */}
        <div className={cn("flex justify-center overflow-x-auto pb-4", !isLandscapeTablet && "lg:col-span-8")}>
          <div
            style={{ width: spec.widthPx, height: spec.heightPx }}
            className={cn(
              "shrink-0 overflow-hidden flex flex-col transition-all duration-200",
              cleanFrame
                ? "rounded-none border border-line shadow-lg"
                : `${spec.bezelRadius} border-[#0D1524] shadow-[0_28px_70px_-18px_rgba(16,30,52,0.45)]`
            )}
          >
            {/* Status Bar */}
            <div
              className={cn(
                "flex items-center justify-between px-6 py-2 text-[11px] font-semibold shrink-0",
                screen === "reader" && readerSurface === "NIGHT"
                  ? "bg-[#0B1220] text-white/80"
                  : screen === "reader" && readerSurface === "SEPIA"
                    ? "bg-[#F4ECD8] text-[#3B2F23]"
                    : darkApp
                      ? "bg-[#0B1220] text-white/80"
                      : "bg-[#F5F8FD] text-[#101E34]"
              )}
            >
              <span>9:41</span>
              {!cleanFrame && device === "phone" && <div className="h-3.5 w-20 rounded-full bg-black/85" />}
              <span>Wi-Fi • 100%</span>
            </div>

            {/* Active App Screen Content */}
            <div className={cn("flex-1 overflow-y-auto", appBg)}>
              {screen === "onboarding" && (
                <div className="flex h-full flex-col justify-between p-6 text-center max-w-md mx-auto">
                  <div />
                  <div className="space-y-5">
                    <div className="relative mx-auto h-24 w-24 overflow-hidden rounded-full border-2 border-[#C99A3B] bg-white p-1 shadow-md">
                      <Image src={BRAND.logo.primary} alt={BRAND.logo.alt} fill sizes="96px" className="object-contain" />
                    </div>
                    <div>
                      <h2 className="font-serif text-3xl font-bold">JSS Reader</h2>
                      <p className={cn("mt-2 text-sm", mutedText)}>
                        Medical textbooks and pathology references by Dr. Siva Kumar.
                      </p>
                    </div>
                    <div className={cn("rounded-2xl border p-4 text-left space-y-3 text-xs", cardBg)}>
                      <div className="flex items-center gap-2.5">
                        <BookOpen className="h-4 w-4 text-royal shrink-0" />
                        <span>Your personal library, synced to your email</span>
                      </div>
                      <div className="flex items-center gap-2.5">
                        <CheckCircle2 className="h-4 w-4 text-royal shrink-0" />
                        <span>Bookmarks, notes &amp; Day, Sepia, or Night reading</span>
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => setScreen("login")}
                    className="w-full rounded-2xl bg-[#1D4ED8] py-3.5 text-sm font-semibold text-white cursor-pointer"
                  >
                    Get Started
                  </button>
                </div>
              )}

              {screen === "login" && (
                <div className="flex h-full flex-col justify-between p-6 max-w-md mx-auto">
                  <div className="pt-4 text-center space-y-4">
                    <div className="relative mx-auto h-20 w-20 overflow-hidden rounded-full border-2 border-[#C99A3B] bg-white p-1">
                      <Image src={BRAND.logo.primary} alt={BRAND.logo.alt} fill sizes="80px" className="object-contain" />
                    </div>
                    <div>
                      <h2 className="font-serif text-2xl font-bold">Sign in to JSS</h2>
                      <p className={cn("text-xs mt-1", mutedText)}>Knowledge of Quantum Medicine</p>
                    </div>
                    <div className={cn("mt-6 rounded-2xl border p-5 text-left space-y-4", cardBg)}>
                      <div>
                        <label className={cn("text-[11px] font-semibold", mutedText)}>Email address</label>
                        <div className="mt-1.5 flex items-center gap-2 rounded-xl border border-[#CBD5E1] px-3 py-2.5 text-xs">
                          <Mail className="h-4 w-4 text-[#64748B]" />
                          <span>reader@pathologyprasuna.com</span>
                        </div>
                      </div>
                      <p className={cn("text-[11px]", mutedText)}>
                        We will send a 6-digit code to this email.
                      </p>
                      <button
                        type="button"
                        onClick={() => setScreen("otp")}
                        className="w-full rounded-xl bg-[#1D4ED8] py-3 text-xs font-semibold text-white cursor-pointer"
                      >
                        Continue
                      </button>
                    </div>
                  </div>
                  <p className={cn("text-center text-[11px]", mutedText)}>
                    Books bought on pathologyprasuna.com unlock under your email.
                  </p>
                </div>
              )}

              {screen === "otp" && (
                <div className="p-6 space-y-6 max-w-md mx-auto">
                  <button
                    type="button"
                    onClick={() => setScreen("login")}
                    className="inline-flex items-center gap-1 text-xs font-semibold cursor-pointer"
                  >
                    <ArrowLeft className="h-4 w-4" /> Back
                  </button>
                  <div className="text-center space-y-2 pt-2">
                    <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full border border-[#C99A3B]/60 bg-royal/10 text-royal">
                      <Mail className="h-6 w-6" />
                    </div>
                    <h2 className="font-serif text-2xl font-bold">Check your email</h2>
                    <p className={cn("text-xs", mutedText)}>
                      Enter the 6-digit code sent to <br />
                      <strong className="text-ink dark:text-white">reader@pathologyprasuna.com</strong>
                    </p>
                  </div>
                  <div className={cn("rounded-2xl border p-5 space-y-5", cardBg)}>
                    <div className="grid grid-cols-6 gap-2">
                      {["4", "8", "2", "9", "1", "6"].map((d, i) => (
                        <div
                          key={i}
                          className="flex h-12 items-center justify-center rounded-xl border-2 border-[#1D4ED8]/70 bg-royal/5 font-bold text-base"
                        >
                          {d}
                        </div>
                      ))}
                    </div>
                    <button
                      type="button"
                      onClick={() => setScreen("home")}
                      className="w-full rounded-xl bg-[#1D4ED8] py-3 text-xs font-semibold text-white cursor-pointer"
                    >
                      Verify &amp; Sign In
                    </button>
                  </div>
                </div>
              )}

              {screen === "home" && (
                <div className={cn("space-y-5", isTablet ? "p-6" : "p-4")}>
                  <div className="flex items-center justify-between gap-4">
                    <div className="flex items-center gap-2.5">
                      <div className="relative h-11 w-11 overflow-hidden rounded-full border border-[#C99A3B] bg-white p-0.5">
                        <Image src={BRAND.logo.compact} alt={BRAND.logo.alt} fill sizes="44px" className="object-contain" />
                      </div>
                      <div>
                        <p className={cn("text-[10px]", mutedText)}>Knowledge of</p>
                        <p className="font-serif text-sm font-bold leading-tight">Quantum Medicine</p>
                        <p className={cn("text-[10px] italic", mutedText)}>Learn • Heal • Transform</p>
                      </div>
                    </div>

                    {isLandscapeTablet && (
                      <button
                        type="button"
                        onClick={() => setScreen("explore")}
                        className={cn("flex flex-1 max-w-sm items-center gap-2.5 rounded-full border px-4 py-2 text-left text-xs cursor-pointer", cardBg, mutedText)}
                      >
                        <Search className="h-4 w-4" />
                        <span className="flex-1">Search books, pathology topics...</span>
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => setScreen("notifications")}
                      aria-label="Open notifications"
                      className={cn("relative flex h-9 w-9 items-center justify-center rounded-full border cursor-pointer", cardBg)}
                    >
                      <Bell className="h-4 w-4 text-crimson" />
                      <span className="absolute -right-0.5 -top-0.5 flex h-4 w-4 items-center justify-center rounded-full bg-crimson text-[9px] font-bold text-white">
                        2
                      </span>
                    </button>
                  </div>

                  {!isLandscapeTablet && (
                    <button
                      type="button"
                      onClick={() => setScreen("explore")}
                      className={cn("flex w-full items-center gap-2.5 rounded-full border px-4 py-2.5 text-left text-xs cursor-pointer", cardBg, mutedText)}
                    >
                      <Search className="h-4 w-4" />
                      <span className="flex-1">Search books, pathology topics...</span>
                      <SlidersHorizontal className="h-3.5 w-3.5" />
                    </button>
                  )}

                  {/* Tablet 2-up top row (Doctor + Continue Reading) or stacked */}
                  <div className={cn("gap-4", isLandscapeTablet ? "grid grid-cols-2" : "space-y-4")}>
                    <div className={cn("flex items-center gap-3 rounded-2xl border p-3.5 shadow-xs", cardBg)}>
                      <div className="relative h-16 w-14 shrink-0 overflow-hidden rounded-xl border border-white">
                        <Image src={BRAND.doctor.portrait} alt={BRAND.doctor.name} fill sizes="56px" className="object-cover object-top" />
                      </div>
                      <div className="min-w-0 flex-1">
                        <p className="font-serif text-sm font-bold">{BRAND.doctor.name}</p>
                        <p className="text-[11px] font-bold text-royal">{BRAND.doctor.qualifications}</p>
                        <p className={cn("text-[10px]", mutedText)}>Professor of Pathology • 14 Years Experience</p>
                      </div>
                    </div>

                    {activeBook && (
                      <div className="space-y-2">
                        {!isLandscapeTablet && (
                          <div className="flex items-center justify-between">
                            <h3 className="text-xs font-bold">Continue Reading</h3>
                            <button type="button" onClick={() => setScreen("library")} className="text-[11px] font-semibold text-royal cursor-pointer">
                              View All
                            </button>
                          </div>
                        )}
                        <button
                          type="button"
                          onClick={() => setScreen("reader")}
                          className="w-full h-full rounded-2xl bg-gradient-to-r from-[#0E1F3B] to-[#1D3C70] p-4 text-left text-white shadow-sm cursor-pointer"
                        >
                          <span className="inline-block rounded-full bg-white/90 px-2.5 py-0.5 text-[10px] font-semibold text-[#0E1F3B]">
                            Continue Reading • Page {readerPage} of {activeBook.pageCount || 4}
                          </span>
                          <p className="mt-2 font-serif text-sm font-bold line-clamp-1">{activeBook.title}</p>
                          <div className="mt-3 h-1.5 w-full rounded-full bg-white/25 overflow-hidden">
                            <div className="h-full w-1/3 rounded-full bg-[#60A5FA]" />
                          </div>
                        </button>
                      </div>
                    )}
                  </div>

                  {/* Categories */}
                  {categories.length > 0 && (
                    <div className="space-y-2">
                      <h3 className="text-xs font-bold">Categories</h3>
                      <div className="flex gap-2 overflow-x-auto pb-1">
                        {categories.slice(0, 6).map((cat) => (
                          <button
                            key={cat.id}
                            type="button"
                            onClick={() => setScreen("explore")}
                            className={cn("shrink-0 rounded-xl border px-3 py-2 text-[11px] font-semibold cursor-pointer", cardBg)}
                          >
                            {cat.name}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Featured Books */}
                  <div className="space-y-2">
                    <h3 className="text-xs font-bold">Featured Books</h3>
                    <div
                      className={cn(
                        "grid gap-3",
                        device === "tablet10"
                          ? "grid-cols-4"
                          : device === "tablet7"
                            ? "grid-cols-3"
                            : "grid-cols-2"
                      )}
                    >
                      {books.slice(0, isTablet ? 6 : 4).map((book) => (
                        <button
                          key={book.id}
                          type="button"
                          onClick={() => openBook(book)}
                          className={cn("rounded-2xl border p-2.5 text-left space-y-2 cursor-pointer", cardBg)}
                        >
                          <BookCoverVisual title={book.title} coverUrl={book.coverUrl} className="w-full" />
                          <p className="font-serif text-[11px] font-bold leading-snug line-clamp-2">{book.title}</p>
                          <p className={cn("text-[10px] line-clamp-1", mutedText)}>
                            {book.authors[0]?.name || BRAND.doctor.name}
                          </p>
                        </button>
                      ))}
                    </div>
                  </div>
                </div>
              )}

              {screen === "explore" && (
                <div className={cn("space-y-4", isTablet ? "p-6" : "p-4")}>
                  <h2 className="font-serif text-lg font-bold">Explore Publications</h2>
                  <div className={cn("grid gap-3", isTablet ? "grid-cols-2" : "grid-cols-1")}>
                    {books.map((book) => (
                      <button
                        key={book.id}
                        type="button"
                        onClick={() => openBook(book)}
                        className={cn("flex w-full gap-3 rounded-2xl border p-3 text-left cursor-pointer", cardBg)}
                      >
                        <div className="w-16 shrink-0">
                          <BookCoverVisual title={book.title} coverUrl={book.coverUrl} className="w-full" />
                        </div>
                        <div className="min-w-0 flex-1 space-y-1">
                          <p className="font-serif text-xs font-bold line-clamp-2">{book.title}</p>
                          <p className={cn("text-[10px]", mutedText)}>{book.authors[0]?.name || BRAND.doctor.name}</p>
                          <p className={cn("text-[10px] line-clamp-2", mutedText)}>{book.synopsis}</p>
                        </div>
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {screen === "book_details" && activeBook && (
                <div className={cn("space-y-4", isTablet ? "p-6" : "p-4")}>
                  <button
                    type="button"
                    onClick={() => setScreen("home")}
                    className="inline-flex items-center gap-1 text-xs font-semibold cursor-pointer"
                  >
                    <ArrowLeft className="h-4 w-4" /> Back
                  </button>

                  <div className={cn("gap-5", isLandscapeTablet ? "grid grid-cols-12 items-start" : "space-y-4")}>
                    <div className={cn(isLandscapeTablet && "col-span-5")}>
                      <div className={cn("flex gap-3 rounded-2xl border p-3.5", cardBg)}>
                        <div className="w-24 shrink-0">
                          <BookCoverVisual title={activeBook.title} coverUrl={activeBook.coverUrl} className="w-full" />
                        </div>
                        <div className="space-y-1.5 min-w-0">
                          <h2 className="font-serif text-base font-bold leading-snug">{activeBook.title}</h2>
                          <p className="text-xs font-semibold text-royal">
                            {activeBook.authors[0]?.name || BRAND.doctor.name}
                          </p>
                          <span className="inline-block rounded-md bg-royal/10 px-2 py-0.5 text-[10px] font-semibold text-royal">
                            Digital Book • {activeBook.pageCount || 2} pages
                          </span>
                          {activeBook.reviewCount > 0 && (
                            <div className="flex items-center gap-1 text-[11px] font-semibold">
                              <Star className="h-3.5 w-3.5 fill-[#C99A3B] text-[#C99A3B]" />
                              <span>{activeBook.ratingAvg.toFixed(1)}</span>
                              <span className={mutedText}>({activeBook.reviewCount})</span>
                            </div>
                          )}
                        </div>
                      </div>
                    </div>

                    <div className={cn("space-y-4", isLandscapeTablet && "col-span-7")}>
                      {ownedMode ? (
                        <>
                          <div className="flex items-center gap-2.5 rounded-xl bg-success/12 p-3 text-xs text-success">
                            <CheckCircle2 className="h-4 w-4 shrink-0" />
                            <div>
                              <p className="font-semibold">Unlocked in Your JSS Library</p>
                              <p className="text-[10px] opacity-85">Ready for full-screen study and bookmarks.</p>
                            </div>
                          </div>
                          <button
                            type="button"
                            onClick={() => setScreen("reader")}
                            className="w-full rounded-xl bg-[#1D4ED8] py-3 text-xs font-bold text-white cursor-pointer"
                          >
                            Read Book
                          </button>
                        </>
                      ) : (
                        <>
                          <div className={cn("rounded-xl border border-[#C99A3B]/50 p-3.5 space-y-1.5", cardBg)}>
                            <div className="flex items-center gap-2 text-xs font-bold">
                              <Lock className="h-4 w-4 text-crimson" />
                              <span>Not Unlocked Yet</span>
                            </div>
                            <p className={cn("text-[11px] leading-relaxed", mutedText)}>
                              Buy this book on our website (pathologyprasuna.com) with your email (reader@pathologyprasuna.com), then tap Sync My Library below to unlock and read it here.
                            </p>
                          </div>
                          <button
                            type="button"
                            onClick={() => setOwnedMode(true)}
                            className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#0E1F3B] py-3 text-xs font-bold text-white cursor-pointer"
                          >
                            <RefreshCw className="h-3.5 w-3.5" /> Sync My Library
                          </button>
                        </>
                      )}

                      <div className={cn("rounded-2xl border p-3.5 space-y-1.5", cardBg)}>
                        <p className="text-xs font-bold">Synopsis</p>
                        <p className={cn("text-[11px] leading-relaxed", mutedText)}>{activeBook.synopsis}</p>
                      </div>
                    </div>
                  </div>
                </div>
              )}

              {screen === "library" && (
                <div className={cn("space-y-4", isTablet ? "p-6" : "p-4")}>
                  <div className="flex items-center justify-between">
                    <h2 className="font-serif text-lg font-bold">My Library</h2>
                    <RefreshCw className="h-4 w-4 text-royal" />
                  </div>
                  <div className={cn("grid gap-3", isTablet ? "grid-cols-2" : "grid-cols-1")}>
                    {books.slice(0, 4).map((book, idx) => (
                      <button
                        key={book.id}
                        type="button"
                        onClick={() => {
                          setSelectedBookId(book.id);
                          setScreen("reader");
                        }}
                        className={cn("flex w-full gap-3 rounded-2xl border p-3 text-left cursor-pointer", cardBg)}
                      >
                        <div className="w-16 shrink-0">
                          <BookCoverVisual title={book.title} coverUrl={book.coverUrl} className="w-full" />
                        </div>
                        <div className="flex-1 space-y-1.5">
                          <p className="font-serif text-xs font-bold line-clamp-2">{book.title}</p>
                          <div className="h-1.5 w-full rounded-full bg-slate-200 overflow-hidden">
                            <div className="h-full rounded-full bg-royal" style={{ width: `${(idx + 1) * 22}%` }} />
                          </div>
                          <p className={cn("text-[10px]", mutedText)}>{(idx + 1) * 22}% complete • Tap to read</p>
                        </div>
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {screen === "reader" && (
                <div
                  className={cn(
                    "relative flex h-full flex-col justify-between",
                    isTablet ? "px-12 py-6" : "p-5",
                    readerSurface === "DAY" && "bg-[#FFFDF8] text-[#142039]",
                    readerSurface === "SEPIA" && "bg-[#F4ECD8] text-[#3B2F23]",
                    readerSurface === "NIGHT" && "bg-[#0B1220] text-[#E2E8F0]"
                  )}
                >
                  <div className="pointer-events-none absolute inset-0 flex items-center justify-center opacity-[0.06]">
                    <div className="relative h-48 w-48">
                      <Image src={BRAND.logo.primary} alt="" fill sizes="192px" className="object-contain" />
                    </div>
                  </div>

                  <div className="relative z-10 flex items-center justify-between border-b border-current/15 pb-3">
                    <button type="button" onClick={() => setScreen("library")} className="cursor-pointer">
                      <ArrowLeft className="h-4 w-4" />
                    </button>
                    <p className="font-serif text-xs sm:text-sm font-bold line-clamp-1 max-w-[320px]">
                      {activeBook?.title || "Book Reader"}
                    </p>
                    <Bookmark className="h-4 w-4 text-[#C99A3B]" />
                  </div>

                  <div className={cn("relative z-10 flex-1 py-6 space-y-4 mx-auto w-full", isTablet && "max-w-xl")}>
                    <p className="text-[10px] font-bold uppercase tracking-widest text-[#9F1725]">
                      KNOWLEDGE OF QUANTUM MEDICINE • JSS
                    </p>
                    <p className={cn("font-serif leading-7 whitespace-pre-line", isTablet ? "text-base leading-8" : "text-sm")}>
                      {currentPageText}
                    </p>
                  </div>

                  <div className="relative z-10 flex items-center justify-between border-t border-current/15 pt-3 text-xs">
                    <button
                      type="button"
                      onClick={() => setReaderPage((p) => Math.max(1, p - 1))}
                      className="rounded-lg border border-current/20 px-3 py-1 font-semibold cursor-pointer"
                    >
                      Prev
                    </button>
                    <span>
                      Page {readerPage} of {samplePages.length}
                    </span>
                    <button
                      type="button"
                      onClick={() => setReaderPage((p) => (p >= samplePages.length ? 1 : p + 1))}
                      className="rounded-lg border border-current/20 px-3 py-1 font-semibold cursor-pointer"
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}

              {screen === "notifications" && (
                <div className={cn("space-y-3", isTablet ? "p-6 max-w-xl mx-auto" : "p-4")}>
                  <div className="flex items-center gap-2">
                    <button type="button" onClick={() => setScreen("home")} className="cursor-pointer">
                      <ArrowLeft className="h-4 w-4" />
                    </button>
                    <h2 className="font-serif text-lg font-bold">Notifications</h2>
                  </div>
                  {[
                    { title: "Book Unlocked in Your Library", body: "Your website order is synced and ready to read." },
                    { title: "New Edition Available", body: `${books[0]?.title || "Pathology Series"} is now live.` },
                  ].map((n, i) => (
                    <div key={i} className={cn("rounded-2xl border p-3.5 space-y-1", cardBg)}>
                      <p className="text-xs font-bold">{n.title}</p>
                      <p className={cn("text-[11px]", mutedText)}>{n.body}</p>
                    </div>
                  ))}
                </div>
              )}

              {screen === "profile" && (
                <div className={cn("space-y-4", isTablet ? "p-6 max-w-xl mx-auto" : "p-4")}>
                  <div className="rounded-2xl bg-gradient-to-r from-[#0E1F3B] to-[#1D3C70] p-4 text-white space-y-1">
                    <p className="font-serif text-base font-bold">Reader Account</p>
                    <p className="text-xs text-white/75">reader@pathologyprasuna.com</p>
                  </div>
                  <div className={cn("rounded-2xl border divide-y", cardBg)}>
                    {[
                      { icon: Shield, label: "Single Active Device Protection" },
                      { icon: Bell, label: "Notification Preferences" },
                      { icon: Settings, label: "App Theme & Reader Settings" },
                      { icon: FileText, label: "Privacy Policy & Terms" },
                    ].map((row, idx) => {
                      const Icon = row.icon;
                      return (
                        <div key={idx} className="flex items-center gap-3 px-4 py-3 text-xs font-medium">
                          <Icon className="h-4 w-4 text-royal" />
                          <span>{row.label}</span>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>

            {/* Bottom Tab Navigation */}
            {showBottomBar && (
              <div
                className={cn(
                  "grid grid-cols-5 border-t py-2 text-[10px] font-medium shrink-0",
                  darkApp ? "border-[#263B5E] bg-[#132036] text-[#94A8C8]" : "border-[#E2E8F0] bg-white text-[#64748B]"
                )}
              >
                {[
                  { id: "home" as const, label: "Home", icon: Home },
                  { id: "explore" as const, label: "Explore", icon: Compass },
                  { id: "library" as const, label: "Library", icon: Library },
                  { id: "explore" as const, label: "Wishlist", icon: Heart },
                  { id: "profile" as const, label: "Profile", icon: User },
                ].map((tab, i) => {
                  const Icon = tab.icon;
                  const active = screen === tab.id && i !== 3;
                  return (
                    <button
                      key={i}
                      type="button"
                      onClick={() => setScreen(tab.id)}
                      className={cn(
                        "flex flex-col items-center gap-0.5 cursor-pointer",
                        active && "text-royal font-bold"
                      )}
                    >
                      <Icon className="h-4 w-4" />
                      <span>{tab.label}</span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
