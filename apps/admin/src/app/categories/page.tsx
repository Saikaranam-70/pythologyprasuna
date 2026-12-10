"use client";

import React from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { adminFetch } from "@/lib/api";
import { Badge, Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";

interface Category {
  id: string;
  slug: string;
  name: string;
  description?: string;
  displayOrder: number;
  status: string;
}

export default function AdminCategoriesPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const { data } = useQuery({
    queryKey: ["admin-categories"],
    queryFn: async () => (await adminFetch<Category[]>("/admin/categories")).data ?? [],
  });

  const form = useForm({
    defaultValues: {
      name: "",
      slug: "",
      description: "",
      seoDescription: "",
      displayOrder: 1,
      status: "ACTIVE",
    },
  });

  const saveMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) =>
      adminFetch("/admin/categories", { method: "POST", body: JSON.stringify(payload) }),
    onSuccess: (res) => {
      if (res.success) {
        form.reset();
        qc.invalidateQueries({ queryKey: ["admin-categories"] });
        toast.success("Category saved", "Catalog category list updated.");
      } else {
        toast.error("Could not save category", res.error?.message || "Please verify inputs.");
      }
    },
    onError: () => toast.error("Save failed", "Unable to reach publishing server."),
  });

  return (
    <div className="space-y-8">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">Category Management</h1>
        <p className="text-sm text-ink-secondary">
          Configure publishing categories, SEO descriptions, slugs, and display order.
        </p>
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-5 p-6 space-y-4">
          <h2 className="font-serif text-lg font-bold text-ink">Create Category</h2>
          <form
            onSubmit={form.handleSubmit(
              (v) => saveMutation.mutate(v),
              () => toast.error("Missing required fields", "Category Name and Slug are required.")
            )}
            className="space-y-3"
          >
            <Input placeholder="Category Name (e.g. Pathology) *" {...form.register("name", { required: true })} />
            <Input placeholder="Slug (e.g. pathology) *" {...form.register("slug", { required: true })} />
            <Input type="number" placeholder="Display Order" {...form.register("displayOrder", { valueAsNumber: true })} />
            <textarea
              rows={2}
              placeholder="Category Description"
              {...form.register("description")}
              className="w-full rounded-md border border-line-strong bg-surface p-3 text-sm"
            />
            <Input placeholder="SEO Meta Description" {...form.register("seoDescription")} />
            <Button
              type="submit"
              variant="primary"
              loading={saveMutation.isPending}
              loadingText="Saving Category..."
            >
              Save Category
            </Button>
          </form>
        </Card>

        <Card className="lg:col-span-7 p-6 space-y-4">
          <h2 className="font-serif text-lg font-bold text-ink">Configured Categories</h2>
          <ul className="divide-y divide-line text-sm">
            {(data ?? []).map((cat) => (
              <li key={cat.id} className="py-3 flex items-center justify-between">
                <div>
                  <p className="font-semibold text-ink">{cat.name}</p>
                  <p className="text-xs text-ink-muted">/{cat.slug} &bull; Order #{cat.displayOrder}</p>
                </div>
                <Badge variant={cat.status === "ACTIVE" ? "success" : "default"}>
                  {cat.status}
                </Badge>
              </li>
            ))}
          </ul>
        </Card>
      </div>
    </div>
  );
}
