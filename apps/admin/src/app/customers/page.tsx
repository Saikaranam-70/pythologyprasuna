"use client";

import React, { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { Ban, CheckCircle } from "lucide-react";
import { adminFetch } from "@/lib/api";
import { DataTable } from "@/components/tables/data-table";
import { Badge, Button } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { formatDateShort } from "@/lib/utils";

interface AdminCustomer {
  id: string;
  email: string;
  status: string;
  emailVerified: boolean;
  lastLoginAt?: string;
  createdAt: string;
}

export default function AdminCustomersPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [pendingUserId, setPendingUserId] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ["admin-customers"],
    queryFn: async () => (await adminFetch<AdminCustomer[]>("/admin/customers")).data ?? [],
  });

  const statusMutation = useMutation({
    mutationFn: async ({ userId, status }: { userId: string; status: string }) => {
      setPendingUserId(userId);
      return adminFetch(`/admin/customers/${userId}/status`, {
        method: "POST",
        body: JSON.stringify({ status }),
      });
    },
    onSuccess: (res, vars) => {
      setPendingUserId(null);
      if (res.success) {
        toast.success(`Account ${vars.status.toLowerCase()}`);
        qc.invalidateQueries({ queryKey: ["admin-customers"] });
      } else {
        toast.error("Action failed", res.error?.message || "Unable to update customer status.");
      }
    },
    onError: () => {
      setPendingUserId(null);
      toast.error("Network error", "Unable to update account status.");
    },
  });

  const columns: ColumnDef<AdminCustomer, unknown>[] = [
    { accessorKey: "email", header: "Email" },
    {
      accessorKey: "emailVerified",
      header: "OTP Verified",
      cell: ({ row }) => (
        <Badge variant={row.original.emailVerified ? "success" : "default"}>
          {row.original.emailVerified ? "Verified" : "Unverified"}
        </Badge>
      ),
    },
    {
      accessorKey: "status",
      header: "Status",
      cell: ({ row }) => (
        <Badge variant={row.original.status === "ACTIVE" ? "success" : "danger"}>
          {row.original.status}
        </Badge>
      ),
    },
    {
      accessorKey: "lastLoginAt",
      header: "Last Login",
      cell: ({ row }) => formatDateShort(row.original.lastLoginAt),
    },
    {
      id: "actions",
      header: "Account Action",
      cell: ({ row }) =>
        row.original.status === "ACTIVE" ? (
          <Button
            variant="outline"
            size="sm"
            loading={pendingUserId === row.original.id}
            loadingText="Suspending..."
            onClick={() => statusMutation.mutate({ userId: row.original.id, status: "SUSPENDED" })}
          >
            <Ban className="h-3.5 w-3.5 text-danger" /> Suspend
          </Button>
        ) : (
          <Button
            variant="outline"
            size="sm"
            loading={pendingUserId === row.original.id}
            loadingText="Reactivating..."
            onClick={() => statusMutation.mutate({ userId: row.original.id, status: "ACTIVE" })}
          >
            <CheckCircle className="h-3.5 w-3.5 text-success" /> Reactivate
          </Button>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">Customer Management</h1>
        <p className="text-sm text-ink-secondary">
          Review registered readers, verification status, and account suspension controls.
        </p>
      </div>

      <DataTable
        columns={columns}
        data={data ?? []}
        searchPlaceholder="Search customer email..."
        emptyMessage="No customer accounts registered yet."
      />
    </div>
  );
}
