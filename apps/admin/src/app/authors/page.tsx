"use client";

import React from "react";
import Image from "next/image";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { adminFetch } from "@/lib/api";
import { Badge, Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";

interface Author {
  id: string;
  slug: string;
  name: string;
  qualifications?: string;
  designation?: string;
  experienceYears?: number;
  bio?: string;
  primaryFounder?: boolean;
}

export default function AdminAuthorsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const { data } = useQuery({
    queryKey: ["admin-authors"],
    queryFn: async () => (await adminFetch<Author[]>("/admin/authors")).data ?? [],
  });

  const form = useForm({
    defaultValues: {
      name: "",
      slug: "",
      qualifications: "",
      designation: "",
      experienceYears: 0,
      bio: "",
    },
  });

  const saveMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) =>
      adminFetch("/admin/authors", { method: "POST", body: JSON.stringify(payload) }),
    onSuccess: (res) => {
      if (res.success) {
        form.reset();
        qc.invalidateQueries({ queryKey: ["admin-authors"] });
        toast.success("Author profile saved");
      } else {
        toast.error("Failed to save author", res.error?.message || "Please check all fields.");
      }
    },
    onError: () => toast.error("Save failed", "Unable to reach publishing server."),
  });

  return (
    <div className="space-y-8">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">Author Management</h1>
        <p className="text-sm text-ink-secondary">
          Manage verified author biographies, qualifications, and portraits.
        </p>
      </div>

      <Card className="p-6 flex flex-col sm:flex-row items-center gap-6">
        <div className="relative h-28 w-24 shrink-0 overflow-hidden rounded-lg border border-gold/40">
          <Image
            src="/images/doctor/dr-siva-kumar-800.jpg"
            alt="Dr. Siva Kumar"
            fill
            sizes="96px"
            className="object-cover object-top"
          />
        </div>
        <div className="space-y-1">
          <Badge variant="gold">Founder &amp; Primary Author</Badge>
          <h2 className="font-serif text-xl font-bold text-ink">Dr. Siva Kumar</h2>
          <p className="text-sm text-crimson font-medium">MBBS, MD (Pathology)</p>
          <p className="text-xs text-ink-secondary">
            Professor of Pathology &bull; 14 Years of Teaching Experience
          </p>
        </div>
      </Card>

      <div className="grid gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-5 p-6 space-y-4">
          <h3 className="font-serif text-lg font-bold text-ink">Add / Update Author</h3>
          <form
            onSubmit={form.handleSubmit(
              (vals) => saveMutation.mutate(vals),
              () => toast.error("Missing required fields", "Name and Slug are required.")
            )}
            className="space-y-3"
          >
            <Input placeholder="Full Name *" {...form.register("name", { required: true })} />
            <Input placeholder="Slug (e.g. dr-siva-kumar) *" {...form.register("slug", { required: true })} />
            <Input placeholder="Qualifications" {...form.register("qualifications")} />
            <Input placeholder="Designation" {...form.register("designation")} />
            <Input type="number" placeholder="Years of Experience" {...form.register("experienceYears", { valueAsNumber: true })} />
            <textarea
              rows={3}
              placeholder="Verified Biography"
              {...form.register("bio")}
              className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm"
            />
            <Button
              type="submit"
              variant="primary"
              loading={saveMutation.isPending}
              loadingText="Saving Author..."
            >
              Save Author Profile
            </Button>
          </form>
        </Card>

        <Card className="lg:col-span-7 p-6 space-y-4">
          <h3 className="font-serif text-lg font-bold text-ink">Registered Authors ({data?.length ?? 0})</h3>
          <ul className="divide-y divide-line text-sm">
            {(data ?? []).map((a) => (
              <li key={a.id} className="py-3 flex justify-between items-center">
                <div>
                  <p className="font-semibold text-ink">{a.name}</p>
                  <p className="text-xs text-ink-muted">
                    {a.qualifications} &bull; {a.designation}
                  </p>
                </div>
                {a.primaryFounder && <Badge variant="crimson">Founder</Badge>}
              </li>
            ))}
          </ul>
        </Card>
      </div>
    </div>
  );
}
