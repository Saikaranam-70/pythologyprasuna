"use client";

import React, { useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { Plus, CheckCircle, Archive } from "lucide-react";
import { adminFetch } from "@/lib/api";
import { DataTable } from "@/components/tables/data-table";
import { Badge, Button } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { formatMoneyMinor } from "@/lib/utils";

interface AdminBook {
  id: string;
  slug: string;
  title: string;
  isbn?: string;
  format?: string;
  priceMinor: number;
  currency: string;
  status: string;
  featured: boolean;
  bestseller: boolean;
}

export default function AdminBooksPage() {
  const queryClient = useQueryClient();
  const toast = useToast();
  const [pendingKey, setPendingKey] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ["admin-books"],
    queryFn: async () => (await adminFetch<AdminBook[]>("/admin/books")).data ?? [],
  });

  const statusMutation = useMutation({
    mutationFn: async ({ bookId, status }: { bookId: string; status: string }) => {
      setPendingKey(`${bookId}:${status}`);
      return adminFetch(`/admin/books/${bookId}/status`, {
        method: "POST",
        body: JSON.stringify({ status }),
      });
    },
    onSuccess: (res, vars) => {
      setPendingKey(null);
      if (res.success) {
        toast.success(`Book marked ${vars.status}`, "Catalog updated cleanly.");
        queryClient.invalidateQueries({ queryKey: ["admin-books"] });
      } else {
        toast.error("Status update failed", res.error?.message || "Please try again.");
      }
    },
    onError: () => {
      setPendingKey(null);
      toast.error("Request failed", "Unable to reach publishing server.");
    },
  });

  const columns: ColumnDef<AdminBook, unknown>[] = [
    {
      accessorKey: "title",
      header: "Book Title",
      cell: ({ row }) => (
        <div>
          <p className="font-serif font-bold text-ink">{row.original.title}</p>
          <p className="text-xs text-ink-muted">/{row.original.slug}</p>
        </div>
      ),
    },
    {
      accessorKey: "isbn",
      header: "ISBN",
      cell: ({ row }) => row.original.isbn || "—",
    },
    {
      accessorKey: "format",
      header: "Format",
      cell: ({ row }) => <Badge variant="royal">{row.original.format || "EPUB"}</Badge>,
    },
    {
      accessorKey: "priceMinor",
      header: "Price",
      cell: ({ row }) => formatMoneyMinor(row.original.priceMinor, row.original.currency || "INR"),
    },
    {
      accessorKey: "status",
      header: "Status",
      cell: ({ row }) => {
        const s = row.original.status;
        const variant = s === "PUBLISHED" ? "success" : s === "ARCHIVED" ? "danger" : "warning";
        return <Badge variant={variant}>{s}</Badge>;
      },
    },
    {
      id: "actions",
      header: "Actions",
      cell: ({ row }) => (
        <div className="flex gap-1.5">
          {row.original.status !== "PUBLISHED" && (
            <Button
              variant="outline"
              size="sm"
              loading={pendingKey === `${row.original.id}:PUBLISHED`}
              loadingText="Publishing..."
              onClick={() => statusMutation.mutate({ bookId: row.original.id, status: "PUBLISHED" })}
            >
              <CheckCircle className="h-3.5 w-3.5 text-success" /> Publish
            </Button>
          )}
          {row.original.status !== "ARCHIVED" && (
            <Button
              variant="ghost"
              size="sm"
              loading={pendingKey === `${row.original.id}:ARCHIVED`}
              loadingText="Archiving..."
              onClick={() => statusMutation.mutate({ bookId: row.original.id, status: "ARCHIVED" })}
            >
              <Archive className="h-3.5 w-3.5" /> Archive
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-serif text-3xl font-bold text-ink">Book Management</h1>
          <p className="text-sm text-ink-secondary">
            Manage editions, pricing, cover photos, EPUB/PDF content versions, and scheduled releases.
          </p>
        </div>
        <Link href="/books/new">
          <Button variant="primary">
            <Plus className="h-4 w-4" /> Multi-Step Book Upload
          </Button>
        </Link>
      </div>

      <DataTable
        columns={columns}
        data={data ?? []}
        searchPlaceholder="Search books by title, slug, or ISBN..."
        emptyMessage="No books in the catalog yet. Use Multi-Step Book Upload to add the first edition."
      />
    </div>
  );
}
