"use client";

import React, { useEffect, useState } from "react";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Mail, KeyRound, AlertCircle, ArrowLeft, RefreshCw } from "lucide-react";
import { Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { adminFetch } from "@/lib/api";
import { parseRolesFromJwt } from "@/lib/auth";
import { useAdminAuth } from "@/components/providers/admin-providers";

const ADMIN_EMAIL = "pathologyprasuna@gmail.com";

const emailSchema = z.object({
  email: z
    .string()
    .email("Enter a valid admin email address.")
    .refine(
      (v) => v.trim().toLowerCase() === ADMIN_EMAIL,
      `Only ${ADMIN_EMAIL} is authorized to sign in.`
    ),
});

const otpSchema = z.object({
  otp: z.string().regex(/^\d{6}$/, "Enter the 6-digit verification code sent to Gmail."),
});

function getSafeNextPath(): string {
  if (typeof window === "undefined") return "/";
  const next = new URLSearchParams(window.location.search).get("next");
  if (next && next.startsWith("/") && !next.startsWith("//")) {
    return next;
  }
  return "/";
}

export default function AdminLoginPage() {
  const router = useRouter();
  const toast = useToast();
  const { session, loginSession } = useAdminAuth();
  const [otpSentEmail, setOtpSentEmail] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [resending, setResending] = useState(false);

  useEffect(() => {
    if (session) {
      router.replace(getSafeNextPath());
    }
  }, [session, router]);

  const emailForm = useForm<z.infer<typeof emailSchema>>({
    resolver: zodResolver(emailSchema),
    defaultValues: { email: ADMIN_EMAIL },
  });

  const otpForm = useForm<z.infer<typeof otpSchema>>({
    resolver: zodResolver(otpSchema),
    defaultValues: { otp: "" },
  });

  const completeLogin = (bundle: {
    accessToken: string;
    refreshToken: string;
    userId: string;
    email: string;
  }) => {
    loginSession({
      accessToken: bundle.accessToken,
      refreshToken: bundle.refreshToken,
      userId: bundle.userId,
      email: bundle.email,
      roles: parseRolesFromJwt(bundle.accessToken),
    });
    router.replace(getSafeNextPath());
  };

  const onRequestOtp = async (values: z.infer<typeof emailSchema>) => {
    setErrorMsg(null);
    const targetEmail = values.email.trim().toLowerCase();
    const res = await adminFetch<{ sent: boolean }>("/auth/admin/otp/request", {
      method: "POST",
      body: JSON.stringify({ email: targetEmail }),
    });

    if (!res.success) {
      const msg = res.error?.message || "Unable to send OTP email.";
      setErrorMsg(msg);
      toast.error("OTP request failed", msg);
      return;
    }

    otpForm.reset({ otp: "" });
    setOtpSentEmail(targetEmail);
    toast.success("OTP sent", `Check ${targetEmail} for your 6-digit login code.`);
  };

  const onResendOtp = async () => {
    if (!otpSentEmail || resending) return;
    setResending(true);
    setErrorMsg(null);
    const res = await adminFetch<{ sent: boolean }>("/auth/admin/otp/request", {
      method: "POST",
      body: JSON.stringify({ email: otpSentEmail }),
    });
    setResending(false);

    if (!res.success) {
      const msg = res.error?.message || "Unable to resend OTP right now.";
      setErrorMsg(msg);
      toast.error("Resend failed", msg);
      return;
    }
    toast.success("OTP resent", `A new 6-digit code was sent to ${otpSentEmail}.`);
  };

  const onVerifyOtp = async (values: z.infer<typeof otpSchema>) => {
    if (!otpSentEmail) return;
    setErrorMsg(null);
    const res = await adminFetch<{
      accessToken: string;
      refreshToken: string;
      userId: string;
      email: string;
    }>("/auth/admin/otp/verify", {
      method: "POST",
      body: JSON.stringify({
        email: otpSentEmail,
        otp: values.otp.trim(),
      }),
    });

    if (!res.success || !res.data) {
      const msg = res.error?.message || "Invalid or expired OTP code.";
      setErrorMsg(msg);
      toast.error("Verification failed", msg);
      return;
    }

    toast.success("Signed in", "Welcome to Knowledge of Quantum Medicine Admin.");
    completeLogin(res.data);
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-canvas px-4 py-12">
      <Card className="w-full max-w-md p-8 space-y-6">
        <div className="flex flex-col items-center text-center space-y-3">
          <div className="relative h-16 w-16 overflow-hidden rounded-full border border-gold/50 bg-white">
            <Image
              src="/images/brand/kqm-logo-192.png"
              alt="Knowledge of Quantum Medicine"
              fill
              sizes="64px"
              className="object-contain p-1"
            />
          </div>
          <div>
            <h1 className="font-serif text-2xl font-bold text-ink">
              Admin Console Sign In
            </h1>
            <p className="text-xs text-ink-muted mt-1">
              Knowledge of Quantum Medicine &bull; Gmail OTP Verification
            </p>
          </div>
        </div>

        {!otpSentEmail ? (
          <form onSubmit={emailForm.handleSubmit(onRequestOtp)} className="space-y-4" noValidate>
            <div className="rounded-lg border border-gold/40 bg-subtle/60 px-3 py-2 text-xs text-ink-secondary">
              One-time login codes are sent exclusively to{" "}
              <strong className="text-ink">{ADMIN_EMAIL}</strong>.
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Authorized Admin Gmail
              </label>
              <Input
                type="email"
                placeholder={ADMIN_EMAIL}
                {...emailForm.register("email")}
              />
              {emailForm.formState.errors.email && (
                <p className="mt-1 text-xs text-danger">
                  {emailForm.formState.errors.email.message}
                </p>
              )}
            </div>
            <Button
              type="submit"
              variant="primary"
              className="w-full"
              loading={emailForm.formState.isSubmitting}
              loadingText="Sending OTP to Gmail..."
            >
              <Mail className="h-4 w-4" />
              Send Verification OTP
            </Button>
          </form>
        ) : (
          <form onSubmit={otpForm.handleSubmit(onVerifyOtp)} className="space-y-4" noValidate>
            <div className="rounded-lg border border-gold/40 bg-subtle/60 px-3 py-2 text-xs text-ink-secondary">
              Enter the 6-digit verification code sent to{" "}
              <strong className="text-ink">{otpSentEmail}</strong>.
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                6-Digit Gmail OTP
              </label>
              <Input
                inputMode="numeric"
                maxLength={6}
                placeholder="000000"
                autoFocus
                {...otpForm.register("otp")}
              />
              {otpForm.formState.errors.otp && (
                <p className="mt-1 text-xs text-danger">
                  {otpForm.formState.errors.otp.message}
                </p>
              )}
            </div>
            <Button
              type="submit"
              variant="primary"
              className="w-full"
              loading={otpForm.formState.isSubmitting}
              loadingText="Verifying OTP..."
            >
              <KeyRound className="h-4 w-4" />
              Verify OTP &amp; Enter Console
            </Button>
            <div className="flex items-center justify-between pt-1 text-xs">
              <button
                type="button"
                onClick={() => {
                  setOtpSentEmail(null);
                  setErrorMsg(null);
                }}
                className="inline-flex items-center gap-1 text-ink-secondary hover:text-ink cursor-pointer"
              >
                <ArrowLeft className="h-3.5 w-3.5" /> Back
              </button>
              <button
                type="button"
                disabled={resending}
                onClick={onResendOtp}
                className="inline-flex items-center gap-1 font-semibold text-crimson hover:underline disabled:opacity-50 cursor-pointer"
              >
                <RefreshCw className="h-3.5 w-3.5" /> {resending ? "Sending..." : "Resend OTP"}
              </button>
            </div>
          </form>
        )}

        {errorMsg && (
          <div className="rounded-md border border-danger/30 bg-danger/10 p-3 text-xs text-danger flex items-start gap-2">
            <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
            <span>{errorMsg}</span>
          </div>
        )}
      </Card>
    </div>
  );
}
