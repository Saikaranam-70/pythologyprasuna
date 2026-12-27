"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { useSearchParams } from "next/navigation";
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  CheckCircle2,
  Download,
  Loader2,
  Lock,
  Mail,
  ShieldCheck,
  Smartphone,
  Tag,
} from "lucide-react";
import { apiFetch } from "@/lib/api/client";
import { useCart } from "@/components/providers/cart-provider";
import type { Book, CartItem } from "@/lib/types/publishing";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Input } from "@/components/ui/input";
import { formatPriceMinor } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

interface QuoteData {
  subtotalMinor: number;
  discountTotalMinor: number;
  taxTotalMinor: number;
  grandTotalMinor: number;
  currency: string;
}

interface WebsiteOrderData {
  orderId: string;
  orderNumber: string;
  razorpayOrderId: string;
  amountMinor: number;
  currency: string;
  razorpayKeyId: string;
  customerEmail: string;
  bookTitlesSummary: string;
}

interface VerifyPaymentData {
  confirmed: boolean;
  orderNumber: string;
  customerEmail: string;
  unlockedBookTitles: string[];
}

interface RazorpaySuccessPayload {
  razorpay_payment_id: string;
  razorpay_order_id: string;
  razorpay_signature: string;
}

interface RazorpayInstance {
  open: () => void;
  on: (event: string, cb: (resp: { error?: { description?: string } }) => void) => void;
}

declare global {
  interface Window {
    Razorpay?: new (options: Record<string, unknown>) => RazorpayInstance;
  }
}

function loadRazorpayScript(): Promise<boolean> {
  if (typeof window === "undefined") return Promise.resolve(false);
  if (window.Razorpay) return Promise.resolve(true);

  return new Promise((resolve) => {
    const existing = document.querySelector<HTMLScriptElement>(
      'script[src="https://checkout.razorpay.com/v1/checkout.js"]'
    );
    if (existing) {
      existing.addEventListener("load", () => resolve(Boolean(window.Razorpay)), { once: true });
      existing.addEventListener("error", () => resolve(false), { once: true });
      return;
    }
    const script = document.createElement("script");
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.async = true;
    script.onload = () => resolve(Boolean(window.Razorpay));
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
}

export function WebsiteCheckoutClient() {
  const searchParams = useSearchParams();
  const singleBookSlug = searchParams.get("book");
  const { items: cartItems, clearCart } = useCart();

  const [singleBookItem, setSingleBookItem] = useState<CartItem | null>(null);
  const [loadedSlug, setLoadedSlug] = useState<string | null>(null);

  const [email, setEmail] = useState("");
  const [confirmEmail, setConfirmEmail] = useState("");
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [couponCode, setCouponCode] = useState("");
  const [quote, setQuote] = useState<QuoteData | null>(null);
  const [couponStatus, setCouponStatus] = useState<string | null>(null);
  const [applyingCoupon, setApplyingCoupon] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [verifiedOrder, setVerifiedOrder] = useState<VerifyPaymentData | null>(null);

  useEffect(() => {
    if (!singleBookSlug) return;
    let active = true;
    apiFetch<Book>(`/books/${encodeURIComponent(singleBookSlug)}`).then((res) => {
      if (!active) return;
      if (res.success && res.data) {
        const b = res.data;
        setSingleBookItem({
          bookId: b.id,
          slug: b.slug,
          title: b.title,
          authorName: b.authors.map((a) => a.name).join(", ") || BRAND.doctor.name,
          coverUrl: b.coverUrl,
          priceMinor: b.priceMinor,
          discountPriceMinor: b.discountPriceMinor,
          currency: b.currency || "INR",
        });
      } else {
        setSingleBookItem(null);
      }
      setLoadedSlug(singleBookSlug);
    });
    return () => {
      active = false;
    };
  }, [singleBookSlug]);

  const loadingBook = Boolean(singleBookSlug) && loadedSlug !== singleBookSlug;

  const checkoutItems = useMemo(() => {
    if (singleBookSlug) {
      return loadedSlug === singleBookSlug && singleBookItem ? [singleBookItem] : [];
    }
    return cartItems;
  }, [singleBookSlug, loadedSlug, singleBookItem, cartItems]);

  const defaultTotalMinor = checkoutItems.reduce(
    (sum, item) => sum + (item.discountPriceMinor ?? item.priceMinor),
    0
  );
  const payableMinor = quote?.grandTotalMinor ?? defaultTotalMinor;
  const currency = checkoutItems[0]?.currency || "INR";

  const handleApplyCoupon = async () => {
    if (checkoutItems.length === 0) return;
    const code = couponCode.trim().toUpperCase();
    if (!code) {
      setQuote(null);
      setCouponStatus(null);
      return;
    }
    setApplyingCoupon(true);
    setCouponStatus(null);
    setErrorMessage(null);
    const res = await apiFetch<QuoteData>("/orders/quote", {
      method: "POST",
      body: JSON.stringify({
        bookIds: checkoutItems.map((i) => i.bookId),
        couponCode: code,
      }),
    });
    setApplyingCoupon(false);
    if (res.success && res.data) {
      setQuote(res.data);
      setCouponStatus(
        res.data.discountTotalMinor > 0
          ? `Coupon ${code} applied (-${formatPriceMinor(res.data.discountTotalMinor, currency)})`
          : "Coupon applied."
      );
    } else {
      setQuote(null);
      setCouponStatus(res.error?.message || "Invalid or expired coupon code.");
    }
  };

  const handlePayWithRazorpay = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);

    if (checkoutItems.length === 0) {
      setErrorMessage("Please add at least one book before checking out.");
      return;
    }

    const trimmedEmail = email.trim().toLowerCase();
    const trimmedConfirm = confirmEmail.trim().toLowerCase();
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(trimmedEmail)) {
      setErrorMessage("Please enter a valid email address.");
      return;
    }
    if (trimmedEmail !== trimmedConfirm) {
      setErrorMessage("Both email fields must match so your JSS access goes to the exact email.");
      return;
    }

    setSubmitting(true);
    const sdkReady = await loadRazorpayScript();
    if (!sdkReady || !window.Razorpay) {
      setSubmitting(false);
      setErrorMessage("Unable to load Razorpay Checkout right now. Please check your internet connection and retry.");
      return;
    }

    const idemKey =
      typeof crypto !== "undefined" && crypto.randomUUID
        ? crypto.randomUUID()
        : `web-${Date.now()}-${Math.random().toString(16).slice(2)}`;

    const orderRes = await apiFetch<WebsiteOrderData>("/orders/website-checkout", {
      method: "POST",
      timeoutMs: 45000,
      headers: { "Idempotency-Key": idemKey },
      body: JSON.stringify({
        email: trimmedEmail,
        fullName: fullName.trim() || undefined,
        phone: phone.trim() || undefined,
        bookIds: checkoutItems.map((i) => i.bookId),
        couponCode: couponCode.trim().toUpperCase() || undefined,
      }),
    });

    if (!orderRes.success || !orderRes.data) {
      setSubmitting(false);
      setErrorMessage(orderRes.error?.message || "Unable to initialize Razorpay order.");
      return;
    }

    const orderData = orderRes.data;
    if (!orderData.razorpayKeyId || orderData.razorpayOrderId.startsWith("order_dev_")) {
      setSubmitting(false);
      setErrorMessage("Live Razorpay credentials are not configured on the backend server yet.");
      return;
    }

    const rzp = new window.Razorpay({
      key: orderData.razorpayKeyId,
      amount: orderData.amountMinor,
      currency: orderData.currency || "INR",
      name: BRAND.shortName,
      description: orderData.bookTitlesSummary || "Digital Academic Publication",
      image: `${window.location.origin}${BRAND.logo.primary}`,
      order_id: orderData.razorpayOrderId,
      prefill: {
        name: fullName.trim() || undefined,
        email: orderData.customerEmail,
        contact: phone.trim() || undefined,
      },
      notes: {
        customerEmail: orderData.customerEmail,
        orderNumber: orderData.orderNumber,
      },
      theme: {
        color: "#9F1725",
      },
      modal: {
        ondismiss: () => {
          setSubmitting(false);
        },
      },
      handler: async (paymentResponse: RazorpaySuccessPayload) => {
        const verifyRes = await apiFetch<VerifyPaymentData>("/payments/razorpay/verify-website", {
          method: "POST",
          timeoutMs: 45000,
          body: JSON.stringify({
            email: orderData.customerEmail,
            orderId: orderData.orderId,
            razorpay_order_id: paymentResponse.razorpay_order_id,
            razorpay_payment_id: paymentResponse.razorpay_payment_id,
            razorpay_signature: paymentResponse.razorpay_signature,
          }),
        });
        setSubmitting(false);

        if (verifyRes.success && verifyRes.data?.confirmed) {
          if (!singleBookSlug) {
            clearCart();
          }
          setVerifiedOrder(verifyRes.data);
        } else {
          setErrorMessage(
            verifyRes.error?.message ||
              "Payment received by Razorpay — verification is syncing via webhook. Your order confirmation will arrive shortly."
          );
        }
      },
    });

    rzp.on("payment.failed", (resp) => {
      setSubmitting(false);
      setErrorMessage(resp.error?.description || "Payment was declined or interrupted. No charge was completed.");
    });

    rzp.open();
  };

  if (verifiedOrder) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-12 sm:px-6 sm:py-16">
        <Card className="border-success/40 bg-surface p-7 sm:p-10 space-y-6 shadow-card">
          <div className="flex items-center gap-3">
            <span className="flex h-12 w-12 items-center justify-center rounded-full bg-success/15 text-success">
              <CheckCircle2 className="h-7 w-7" />
            </span>
            <div>
              <Badge variant="success">Payment Verified</Badge>
              <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink mt-1">
                Order Confirmed: {verifiedOrder.orderNumber}
              </h1>
            </div>
          </div>

          <div className="rounded-xl border border-gold/40 bg-navy p-5 text-white space-y-2.5">
            <p className="flex items-center gap-2 font-serif text-base font-bold text-gold-soft">
              <Smartphone className="h-4 w-4" />
              How to Read Your Purchased Books in {BRAND.mobileAppName}
            </p>
            <ol className="list-decimal list-inside space-y-1.5 text-sm text-[#DCE5F5]">
              <li>
                Open the <strong className="text-white">{BRAND.mobileAppName}</strong> app on your Android phone.
              </li>
              <li>
                Sign in using the exact email:{" "}
                <strong className="text-gold-soft">{verifiedOrder.customerEmail}</strong>
              </li>
              <li>
                Enter the verification OTP and open <strong className="text-white">My Library</strong> — your books are already unlocked.
              </li>
            </ol>
          </div>

          {verifiedOrder.unlockedBookTitles.length > 0 && (
            <div className="space-y-2">
              <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
                Unlocked Editions
              </p>
              <ul className="space-y-1.5">
                {verifiedOrder.unlockedBookTitles.map((title) => (
                  <li key={title} className="flex items-center gap-2 text-sm font-semibold text-ink">
                    <CheckCircle2 className="h-4 w-4 text-success shrink-0" />
                    <span>{title}</span>
                  </li>
                ))}
              </ul>
            </div>
          )}

          <div className="flex flex-wrap gap-3 pt-2">
            <Button
              type="button"
              variant="primary"
              size="md"
              onClick={() => {
                const isAndroid = typeof navigator !== "undefined" && /Android/i.test(navigator.userAgent);
                const fallbackUrl = BRAND.androidApp.isPlayStoreLive
                  ? BRAND.androidApp.downloadUrl
                  : `${window.location.origin}${BRAND.androidApp.downloadUrl}`;
                if (isAndroid) {
                  window.location.href = `intent://library#Intent;scheme=jss;package=com.kqm.jss;S.browser_fallback_url=${encodeURIComponent(fallbackUrl)};end`;
                } else {
                  window.location.href = fallbackUrl;
                }
              }}
            >
              <Smartphone className="h-4 w-4" />
              Open {BRAND.mobileAppName} App
            </Button>
            <a
              href={BRAND.androidApp.downloadUrl}
              download={BRAND.androidApp.isPlayStoreLive ? undefined : BRAND.androidApp.fileName}
              target={BRAND.androidApp.isPlayStoreLive ? "_blank" : undefined}
              rel={BRAND.androidApp.isPlayStoreLive ? "noopener noreferrer" : undefined}
            >
              <Button variant="gold" size="md">
                <Download className="h-4 w-4" />
                {BRAND.androidApp.isPlayStoreLive
                  ? `Get ${BRAND.mobileAppName} on Google Play`
                  : `Download ${BRAND.mobileAppName} for Android`}
              </Button>
            </a>
            <Link href="/books">
              <Button variant="outline" size="md">
                Browse More Books
              </Button>
            </Link>
            <Link href="/">
              <Button variant="outline" size="md">
                Back to Home
              </Button>
            </Link>
          </div>
        </Card>
      </div>
    );
  }

  if (loadingBook) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-20 text-center space-y-3">
        <Loader2 className="h-8 w-8 animate-spin text-crimson mx-auto" />
        <p className="text-sm text-ink-secondary">Preparing edition checkout...</p>
      </div>
    );
  }

  if (checkoutItems.length === 0) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center space-y-5">
        <Card className="p-8 space-y-4">
          <BookOpen className="h-10 w-10 text-crimson mx-auto" />
          <h1 className="font-serif text-2xl font-bold text-ink">No Books Selected</h1>
          <p className="text-sm text-ink-secondary">
            Choose a book from Knowledge of Quantum Medicine first to complete checkout.
          </p>
          <Link href="/books">
            <Button variant="primary">Explore Books</Button>
          </Link>
        </Card>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8 space-y-8">
      <div>
        <Link
          href={singleBookSlug ? `/books/${encodeURIComponent(singleBookSlug)}` : "/cart"}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-ink-muted hover:text-crimson transition-colors"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          <span>{singleBookSlug ? "Back to Book Details" : "Back to Cart"}</span>
        </Link>
        <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink mt-2">
          Secure Website Checkout
        </h1>
        <p className="text-sm text-ink-secondary mt-1">
          Direct Razorpay payment for {BRAND.shortName} &bull; Unlocks immediately in the {BRAND.mobileAppName} reader app.
        </p>
      </div>

      <form onSubmit={handlePayWithRazorpay} className="grid gap-8 lg:grid-cols-12 items-start">
        {/* Left: Buyer Email & Account Binding Form */}
        <Card className="lg:col-span-7 border-line bg-surface p-6 sm:p-8 space-y-6 shadow-card">
          <div className="flex items-start gap-3 rounded-xl border border-gold/40 bg-subtle/60 p-4">
            <Mail className="h-5 w-5 text-crimson shrink-0 mt-0.5" />
            <div className="text-xs sm:text-sm leading-relaxed text-ink-secondary">
              <strong className="text-ink block">Important: Enter your JSS App Email</strong>
              Your purchased books will be bound to this email address. Log in with this same email inside the{" "}
              <strong className="text-ink">{BRAND.mobileAppName}</strong> Android app to unlock and read.
            </div>
          </div>

          <div className="space-y-4">
            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                Email Address (for JSS App Access) *
              </label>
              <Input
                type="email"
                required
                placeholder="you@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>

            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                Confirm Email Address *
              </label>
              <Input
                type="email"
                required
                placeholder="Re-enter your email address"
                value={confirmEmail}
                onChange={(e) => setConfirmEmail(e.target.value)}
              />
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                  Full Name (optional)
                </label>
                <Input
                  type="text"
                  placeholder="Dr. / Student Name"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                />
              </div>
              <div>
                <label className="block text-xs font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                  Phone Number (optional)
                </label>
                <Input
                  type="tel"
                  placeholder="10-digit mobile for UPI"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                />
              </div>
            </div>
          </div>

          {errorMessage && (
            <div className="rounded-lg border border-danger/40 bg-danger/10 p-3.5 text-sm text-danger">
              {errorMessage}
            </div>
          )}

          <Button
            type="submit"
            variant="primary"
            size="lg"
            disabled={submitting}
            className="w-full"
          >
            {submitting ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" /> Initializing Razorpay Checkout...
              </>
            ) : (
              <>
                <Lock className="h-4 w-4" /> Pay {formatPriceMinor(payableMinor, currency)} with Razorpay{" "}
                <ArrowRight className="h-4 w-4" />
              </>
            )}
          </Button>

          <p className="text-[11px] text-center text-ink-muted flex items-center justify-center gap-1.5">
            <ShieldCheck className="h-3.5 w-3.5 text-success shrink-0" />
            256-bit encrypted checkout via Razorpay &bull; Instant entitlement activation upon signature confirmation.
          </p>
        </Card>

        {/* Right: Order Summary & Coupon */}
        <Card className="lg:col-span-5 border-gold/40 bg-surface p-6 space-y-5 shadow-card">
          <h2 className="font-serif text-xl font-bold text-ink border-b border-line pb-3">
            Order Summary ({checkoutItems.length})
          </h2>

          <ul className="space-y-3.5 max-h-80 overflow-y-auto pr-1">
            {checkoutItems.map((item) => {
              const eff = item.discountPriceMinor ?? item.priceMinor;
              return (
                <li key={item.bookId} className="flex items-center justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="relative h-14 w-10 shrink-0 overflow-hidden rounded border border-line bg-navy">
                      {item.coverUrl ? (
                        <Image
                          src={item.coverUrl}
                          alt={item.title}
                          fill
                          sizes="40px"
                          className="object-cover"
                        />
                      ) : (
                        <div className="flex h-full w-full items-center justify-center text-gold-soft">
                          <BookOpen className="h-4 w-4" />
                        </div>
                      )}
                    </div>
                    <div className="min-w-0">
                      <p className="font-serif text-sm font-bold text-ink line-clamp-1">
                        {item.title}
                      </p>
                      <p className="text-xs text-ink-muted truncate">{item.authorName}</p>
                    </div>
                  </div>
                  <span className="text-sm font-bold text-ink shrink-0">
                    {formatPriceMinor(eff, currency)}
                  </span>
                </li>
              );
            })}
          </ul>

          <div className="border-t border-line pt-4 space-y-2">
            <label className="text-xs font-bold uppercase tracking-wider text-ink-muted flex items-center gap-1.5">
              <Tag className="h-3.5 w-3.5 text-crimson" /> Promo / Coupon Code
            </label>
            <div className="flex gap-2">
              <Input
                type="text"
                placeholder="Enter code (if any)"
                value={couponCode}
                onChange={(e) => setCouponCode(e.target.value.toUpperCase())}
              />
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={applyingCoupon}
                onClick={handleApplyCoupon}
                className="shrink-0 px-4"
              >
                {applyingCoupon ? "..." : "Apply"}
              </Button>
            </div>
            {couponStatus && (
              <p className="text-xs font-medium text-crimson">{couponStatus}</p>
            )}
          </div>

          <div className="border-t border-line pt-4 space-y-2 text-sm">
            {quote && quote.discountTotalMinor > 0 && (
              <div className="flex justify-between text-success font-medium">
                <span>Coupon Discount</span>
                <span>-{formatPriceMinor(quote.discountTotalMinor, currency)}</span>
              </div>
            )}
            <div className="flex justify-between items-baseline">
              <span className="font-semibold text-ink">Total Payable</span>
              <span className="font-serif text-2xl font-bold text-crimson">
                {formatPriceMinor(payableMinor, currency)}
              </span>
            </div>
          </div>
        </Card>
      </form>
    </div>
  );
}
