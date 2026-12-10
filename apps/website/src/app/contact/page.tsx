"use client";

import React, { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Mail, CheckCircle2, Globe, BookOpen, Send } from "lucide-react";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { apiFetch } from "@/lib/api/client";
import { BRAND } from "@/lib/brand";

const contactSchema = z.object({
  name: z.string().min(2, "Please enter your name."),
  email: z.string().email("Please enter a valid email address."),
  subject: z.string().min(3, "Please enter a subject."),
  message: z.string().min(10, "Please include at least 10 characters."),
});

type ContactValues = z.infer<typeof contactSchema>;

export default function ContactPage() {
  const [feedback, setFeedback] = useState<{ text: string; isError?: boolean } | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ContactValues>({ resolver: zodResolver(contactSchema) });

  const onSubmit = async (values: ContactValues) => {
    setFeedback(null);
    const res = await apiFetch<{ submitted: boolean }>("/support/contact", {
      method: "POST",
      body: JSON.stringify(values),
    });

    if (res.success) {
      setFeedback({ text: "Your inquiry has been delivered to our support team." });
      reset();
    } else if (res.error?.code === "BACKEND_UNAVAILABLE") {
      setFeedback({
        text: `Your inquiry was validated locally. You can also write directly to ${BRAND.supportEmail}.`,
      });
      reset();
    } else {
      setFeedback({
        text: res.error?.message || "Unable to send message right now.",
        isError: true,
      });
    }
  };

  return (
    <div>
      {/* Editorial Header Band */}
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Contact Publisher" },
            ]}
          />
          <div className="space-y-2">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Publisher Communication
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl lg:text-[2.6rem] font-bold text-ink tracking-tight">
              Contact {BRAND.shortName}
            </h1>
            <p className="max-w-2xl text-sm sm:text-base leading-relaxed text-ink-muted">
              Questions regarding educational editions, institutional orders, billing receipts, or {BRAND.mobileAppName} mobile app device access.
            </p>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-8 lg:grid-cols-12 items-start">
          {/* Validated Contact Form */}
          <Card className="lg:col-span-7 p-6 sm:p-9 border-gold/30">
            <div className="mb-6 pb-4 border-b border-line">
              <h2 className="font-serif text-2xl font-bold text-ink">
                Send an Inquiry
              </h2>
              <p className="text-xs text-ink-muted mt-1">
                Messages route directly to the {BRAND.shortName} publisher support desk.
              </p>
            </div>

            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                    Full Name *
                  </label>
                  <Input placeholder="Your name" {...register("name")} />
                  {errors.name && (
                    <p className="mt-1 text-xs text-danger">{errors.name.message}</p>
                  )}
                </div>
                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                    Email *
                  </label>
                  <Input type="email" placeholder="you@example.com" {...register("email")} />
                  {errors.email && (
                    <p className="mt-1 text-xs text-danger">{errors.email.message}</p>
                  )}
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                  Subject *
                </label>
                <Input
                  placeholder="Book inquiry, payment receipt, or JSS device help"
                  {...register("subject")}
                />
                {errors.subject && (
                  <p className="mt-1 text-xs text-danger">{errors.subject.message}</p>
                )}
              </div>

              <div>
                <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                  Message *
                </label>
                <textarea
                  rows={5}
                  placeholder="How can we assist you?"
                  {...register("message")}
                  className="w-full rounded-lg border border-line-strong bg-surface px-3.5 py-2.5 text-sm text-ink placeholder:text-ink-muted focus:border-gold focus:outline-none focus:ring-2 focus:ring-gold/25"
                />
                {errors.message && (
                  <p className="mt-1 text-xs text-danger">{errors.message.message}</p>
                )}
              </div>

              <Button type="submit" variant="primary" size="lg" disabled={isSubmitting}>
                <Send className="h-4 w-4" />
                {isSubmitting ? "Sending..." : "Send Message"}
              </Button>

              {feedback && (
                <p
                  className={`flex items-center gap-2 rounded-lg border px-4 py-2.5 text-xs font-medium ${
                    feedback.isError
                      ? "border-danger/30 bg-danger/10 text-danger"
                      : "border-success/30 bg-success/10 text-success"
                  }`}
                >
                  <CheckCircle2 className="h-4 w-4 shrink-0" />
                  <span>{feedback.text}</span>
                </p>
              )}
            </form>
          </Card>

          {/* Publisher Information Sidebar */}
          <div className="lg:col-span-5 space-y-5">
            <Card className="p-6 space-y-3 border-gold/40 bg-navy text-white">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-gold/40 bg-white/10 text-gold-soft">
                <Mail className="h-5 w-5" />
              </div>
              <h2 className="font-serif text-lg font-bold text-white">
                Official Support Email
              </h2>
              <p className="text-sm font-medium text-gold-soft">{BRAND.supportEmail}</p>
              <p className="text-xs text-white/70">
                Include your registered {BRAND.mobileAppName} email or order reference for faster resolution.
              </p>
            </Card>

            <Card className="p-6 space-y-3 border-line">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-gold/30 bg-subtle text-crimson">
                <BookOpen className="h-5 w-5" />
              </div>
              <h2 className="font-serif text-lg font-bold text-ink">Publishing Imprint</h2>
              <p className="text-sm font-bold text-ink">{BRAND.shortName}</p>
              <p className="text-xs leading-relaxed text-ink-muted">
                {BRAND.doctor.name} &bull; {BRAND.doctor.qualifications} &bull;{" "}
                {BRAND.doctor.designation} ({BRAND.doctor.teachingExperience})
              </p>
            </Card>

            <Card className="p-6 space-y-3 border-line">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-gold/30 bg-subtle text-royal">
                <Globe className="h-5 w-5" />
              </div>
              <h2 className="font-serif text-lg font-bold text-ink">Website &amp; Mobile App</h2>
              <p className="text-sm leading-relaxed text-ink-secondary">
                Official Showcase: <strong className="text-ink">{BRAND.domain}</strong>
                <br />
                Mobile Reader App: <strong className="text-crimson">{BRAND.mobileAppName}</strong>{" "}
                (Android &amp; iOS)
              </p>
            </Card>
          </div>
        </div>
      </div>
    </div>
  );
}
