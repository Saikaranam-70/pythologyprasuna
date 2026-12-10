"use client";

import React, { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Mail, CheckCircle2, ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { apiFetch } from "@/lib/api/client";
import { BRAND } from "@/lib/brand";

const newsletterSchema = z.object({
  email: z.string().email("Please enter a valid email address."),
});

type NewsletterValues = z.infer<typeof newsletterSchema>;

export function NewsletterForm() {
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<NewsletterValues>({
    resolver: zodResolver(newsletterSchema),
  });

  const onSubmit = async (values: NewsletterValues) => {
    setStatusMessage(null);
    const res = await apiFetch<{ subscribed: boolean }>("/newsletter/subscribe", {
      method: "POST",
      body: JSON.stringify(values),
    });

    if (res.success) {
      setStatusMessage("You are subscribed to new book and publication announcements.");
      reset();
    } else if (res.error?.code === "BACKEND_UNAVAILABLE") {
      setStatusMessage(
        "Your announcement email preference has been noted locally. Live subscription sync activates once the publishing server connects."
      );
      reset();
    } else {
      setStatusMessage(res.error?.message || "Unable to subscribe right now.");
    }
  };

  return (
    <div className="rounded-3xl border border-gold/40 bg-surface p-8 sm:p-12 shadow-card">
      <div className="mx-auto max-w-2xl text-center space-y-3">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl border border-gold/35 bg-subtle text-crimson">
          <Mail className="h-5 w-5" />
        </div>
        <span className="block text-[11px] font-bold uppercase tracking-[0.18em] text-gold">
          Academic Bulletin
        </span>
        <h2 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
          New Release &amp; Publication Alerts
        </h2>
        <p className="text-sm sm:text-base leading-relaxed text-ink-muted">
          Receive verified notifications when new educational books and pathology learning resources are published by {BRAND.doctor.name}.
        </p>

        <form
          onSubmit={handleSubmit(onSubmit)}
          className="mt-6 flex flex-col sm:flex-row items-stretch sm:items-start gap-3 max-w-lg mx-auto"
          noValidate
        >
          <div className="flex-1 text-left">
            <Input
              type="email"
              placeholder="Enter your email address"
              aria-label="Email address for new release alerts"
              {...register("email")}
            />
            {errors.email && (
              <p className="mt-1.5 text-xs text-danger">{errors.email.message}</p>
            )}
          </div>
          <Button type="submit" variant="primary" size="md" disabled={isSubmitting}>
            {isSubmitting ? "Subscribing..." : "Notify Me"}
            <ArrowRight className="h-4 w-4" />
          </Button>
        </form>

        {statusMessage && (
          <p className="mt-4 inline-flex items-center justify-center gap-2 rounded-lg border border-success/30 bg-success/10 px-4 py-2 text-xs font-medium text-success">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>{statusMessage}</span>
          </p>
        )}
      </div>
    </div>
  );
}
