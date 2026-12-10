"use client";

import React, { useEffect, useState, useSyncExternalStore } from "react";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { ShieldCheck, KeyRound, AlertCircle } from "lucide-react";
import { Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { adminFetch } from "@/lib/api";
import { parseRolesFromJwt } from "@/lib/auth";
import { useAdminAuth } from "@/components/providers/admin-providers";

const loginSchema = z.object({
  email: z.string().email("Enter valid administrator email."),
  password: z.string().min(6, "Password is required."),
});

const mfaSchema = z.object({
  code: z.string().regex(/^\d{6}$/, "Enter 6-digit TOTP authenticator code."),
});

function getSafeNextPath(): string {
  if (typeof window === "undefined") return "/";
  const next = new URLSearchParams(window.location.search).get("next");
  if (next && next.startsWith("/") && !next.startsWith("//")) {
    return next;
  }
  return "/";
}

const emptySub = () => () => {};

export default function AdminLoginPage() {
  const router = useRouter();
  const toast = useToast();
  const { session, loginSession } = useAdminAuth();
  const [challengeToken, setChallengeToken] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const isLocalDevHost = useSyncExternalStore(
    emptySub,
    () => window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1",
    () => false
  );

  useEffect(() => {
    if (session) {
      router.replace(getSafeNextPath());
    }
  }, [session, router]);

  const loginForm = useForm<z.infer<typeof loginSchema>>({
    resolver: zodResolver(loginSchema),
  });

  useEffect(() => {
    if (isLocalDevHost && !loginForm.getValues("email")) {
      loginForm.setValue("email", "admin@pathologyprasunna.com");
      loginForm.setValue("password", "KqmAdmin@2026");
    }
  }, [isLocalDevHost, loginForm]);
  const mfaForm = useForm<z.infer<typeof mfaSchema>>({
    resolver: zodResolver(mfaSchema),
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

  const onLogin = async (values: z.infer<typeof loginSchema>) => {
    setErrorMsg(null);
    const res = await adminFetch<{
      mfaRequired: boolean;
      mfaChallengeToken?: string;
      tokens?: { accessToken: string; refreshToken: string; userId: string; email: string };
    }>("/auth/admin/login", {
      method: "POST",
      body: JSON.stringify(values),
    });

    if (!res.success || !res.data) {
      const msg = res.error?.message || "Authentication failed.";
      setErrorMsg(msg);
      toast.error("Sign in failed", msg);
      return;
    }

    if (res.data.mfaRequired && res.data.mfaChallengeToken) {
      setChallengeToken(res.data.mfaChallengeToken);
      toast.info("MFA required", "Enter your 6-digit authenticator code.");
    } else if (res.data.tokens) {
      toast.success("Welcome to KQM Admin");
      completeLogin(res.data.tokens);
    }
  };

  const onVerifyMfa = async (values: z.infer<typeof mfaSchema>) => {
    if (!challengeToken) return;
    setErrorMsg(null);
    const res = await adminFetch<{
      accessToken: string;
      refreshToken: string;
      userId: string;
      email: string;
    }>("/auth/admin/mfa/verify", {
      method: "POST",
      body: JSON.stringify({
        mfaChallengeToken: challengeToken,
        code: values.code,
      }),
    });

    if (!res.success || !res.data) {
      const msg = res.error?.message || "Invalid MFA code.";
      setErrorMsg(msg);
      toast.error("MFA verification failed", msg);
      return;
    }
    toast.success("MFA verified", "Signed into Admin Console.");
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
              Knowledge of Quantum Medicine &bull; RBAC + TOTP MFA Protected
            </p>
          </div>
        </div>

        {!challengeToken ? (
          <form onSubmit={loginForm.handleSubmit(onLogin)} className="space-y-4" noValidate>
            {isLocalDevHost && (
              <div className="rounded-lg border border-gold/40 bg-subtle/60 px-3 py-2 text-xs text-ink-secondary flex items-center justify-between gap-2">
                <span>Local testing admin credentials pre-filled.</span>
                <button
                  type="button"
                  onClick={() => {
                    loginForm.setValue("email", "admin@pathologyprasunna.com");
                    loginForm.setValue("password", "KqmAdmin@2026");
                  }}
                  className="font-semibold text-crimson hover:underline shrink-0 cursor-pointer"
                >
                  Reset Demo
                </button>
              </div>
            )}
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Admin Email
              </label>
              <Input type="email" placeholder="admin@pathologyprasunna.com" {...loginForm.register("email")} />
              {loginForm.formState.errors.email && (
                <p className="mt-1 text-xs text-danger">{loginForm.formState.errors.email.message}</p>
              )}
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Password
              </label>
              <Input type="password" {...loginForm.register("password")} />
              {loginForm.formState.errors.password && (
                <p className="mt-1 text-xs text-danger">{loginForm.formState.errors.password.message}</p>
              )}
            </div>
            <Button
              type="submit"
              variant="primary"
              className="w-full"
              loading={loginForm.formState.isSubmitting}
              loadingText="Signing in..."
            >
              <ShieldCheck className="h-4 w-4" />
              Sign In to Console
            </Button>
          </form>
        ) : (
          <form onSubmit={mfaForm.handleSubmit(onVerifyMfa)} className="space-y-4" noValidate>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                6-Digit Authenticator Code
              </label>
              <Input inputMode="numeric" maxLength={6} placeholder="000000" {...mfaForm.register("code")} />
              {mfaForm.formState.errors.code && (
                <p className="mt-1 text-xs text-danger">{mfaForm.formState.errors.code.message}</p>
              )}
            </div>
            <Button
              type="submit"
              variant="primary"
              className="w-full"
              loading={mfaForm.formState.isSubmitting}
              loadingText="Verifying MFA..."
            >
              <KeyRound className="h-4 w-4" /> Verify MFA &amp; Enter Console
            </Button>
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
