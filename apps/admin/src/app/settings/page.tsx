"use client";

import React from "react";
import { useForm } from "react-hook-form";
import { Lock } from "lucide-react";
import { adminFetch } from "@/lib/api";
import { Badge, Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";

export default function AdminSettingsPage() {
  const toast = useToast();
  const form = useForm({
    defaultValues: {
      brandName: "KNOWLEDGE OF QUANTUM MEDICINE",
      domain: "pathologyprasunna.com",
      mobileAppName: "JSS",
      supportEmail: "support@pathologyprasunna.com",
      gstRatePercent: 0,
      maxActiveDevicesPerAccount: 1,
      maintenanceMode: false,
    },
  });

  const onSave = async (values: Record<string, unknown>) => {
    const res = await adminFetch("/admin/settings/SYSTEM_OPERATIONAL", {
      method: "PUT",
      body: JSON.stringify(values),
    });
    if (res.success) {
      toast.success("System settings saved", "Secrets remain isolated in backend KMS/env.");
    } else {
      toast.error("Failed to update settings", res.error?.message || "Please try again.");
    }
  };

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">System Settings</h1>
        <p className="text-sm text-ink-secondary">
          Configure brand metadata, domain, tax rates, device enforcement policy, and maintenance mode.
        </p>
      </div>

      <Card className="p-6 sm:p-8 space-y-6">
        <div className="flex items-center justify-between border-b border-line pb-4">
          <div className="flex items-center gap-2 text-xs text-ink-secondary">
            <Lock className="h-4 w-4 text-royal" />
            <span>Razorpay, S3, and JWT secrets are never exposed to the Admin browser UI.</span>
          </div>
          <Badge variant="success">Secrets Protected</Badge>
        </div>

        <form onSubmit={form.handleSubmit(onSave)} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Brand Name
              </label>
              <Input {...form.register("brandName")} />
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Website Domain
              </label>
              <Input {...form.register("domain")} />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Mobile App Name
              </label>
              <Input {...form.register("mobileAppName")} />
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Tax Rate (%)
              </label>
              <Input type="number" {...form.register("gstRatePercent", { valueAsNumber: true })} />
            </div>
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-ink-muted mb-1">
                Active Device Limit
              </label>
              <Input type="number" readOnly {...form.register("maxActiveDevicesPerAccount", { valueAsNumber: true })} />
            </div>
          </div>

          <label className="flex items-center gap-2.5 rounded-lg border border-line bg-canvas p-3 text-sm cursor-pointer">
            <input type="checkbox" {...form.register("maintenanceMode")} className="h-4 w-4 accent-crimson" />
            <span>Enable Public Website Maintenance Mode</span>
          </label>

          <Button
            type="submit"
            variant="primary"
            loading={form.formState.isSubmitting}
            loadingText="Saving Settings..."
          >
            Save System Settings
          </Button>
        </form>
      </Card>
    </div>
  );
}
