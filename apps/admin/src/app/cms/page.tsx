"use client";

import React from "react";
import { useForm } from "react-hook-form";
import { adminFetch } from "@/lib/api";
import { Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";

export default function AdminCmsPage() {
  const toast = useToast();
  const form = useForm({
    defaultValues: {
      heroHeading: "Explore Knowledge. Expand Understanding.",
      heroSubheading:
        "Discover educational books and learning resources from Knowledge of Quantum Medicine.",
      aboutPhilosophy: "",
    },
  });

  const onSave = async (vals: {
    heroHeading: string;
    heroSubheading: string;
    aboutPhilosophy: string;
  }) => {
    const res = await adminFetch("/admin/cms/HOME_BUNDLE", {
      method: "PUT",
      body: JSON.stringify(vals),
    });
    if (res.success) {
      toast.success("CMS changes published", "Updated public copy for pathologyprasunna.com.");
    } else {
      toast.error("Unable to publish CMS", res.error?.message || "Please try again.");
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">Website CMS</h1>
        <p className="text-sm text-ink-secondary">
          Manage Hero headlines, Dr. Siva Kumar&apos;s verified educational philosophy, banners, and static pages.
        </p>
      </div>

      <Card className="p-6 sm:p-8">
        <form onSubmit={form.handleSubmit(onSave)} className="space-y-5">
          <div>
            <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
              Homepage Hero Heading
            </label>
            <Input {...form.register("heroHeading")} />
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
              Homepage Hero Subheading
            </label>
            <textarea
              rows={2}
              {...form.register("heroSubheading")}
              className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
              About Dr. Siva Kumar — Educational Philosophy
            </label>
            <textarea
              rows={5}
              placeholder="Client-verified educational philosophy statement..."
              {...form.register("aboutPhilosophy")}
              className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm"
            />
          </div>

          <Button
            type="submit"
            variant="primary"
            loading={form.formState.isSubmitting}
            loadingText="Publishing CMS..."
          >
            Publish CMS Changes
          </Button>
        </form>
      </Card>
    </div>
  );
}
