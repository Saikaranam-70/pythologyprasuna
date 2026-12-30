"use client";

import React, { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { Ban, CheckCircle } from "lucide-react";
import { getSessionSnapshot } from "@/lib/auth";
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
  deletionRequestedAt?: string;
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

  const deletion = useMutation({
    mutationFn: async (customer: AdminCustomer) => {
      const action = customer.deletionRequestedAt ? "complete" : "request";
      const response = await adminFetch(`/admin/customers/${customer.id}/deletion/${action}`, {
        method: "POST",
        body: JSON.stringify({ verified: "yes", email: customer.email }),
      });
      if (!response.success) throw new Error(response.error?.message || "Unable to process request");
    },
    onSuccess: () => {
      toast.success("Deletion queue updated");
      qc.invalidateQueries({ queryKey: ["admin-customers"] });
    },
    onError: (err) => toast.error("Deletion failed", err.message),
  });

  const columns: ColumnDef<AdminCustomer, unknown>[] = [
    { accessorKey: "email", header: "Email" },
    {
      id: "deletion",
      header: "Account deletion",
      cell: ({ row }) => {
        if (!getSessionSnapshot()?.roles.some(role => role === "SUPER_ADMIN" || role === "ADMINISTRATOR")) {
          return <span>Administrator only</span>;
        }
        const customer = row.original;
        const pending = customer.deletionRequestedAt;
        return <div>
          {pending && <div className="text-danger">Requested {formatDateShort(pending)}</div>}
          <Button variant="outline" size="sm" disabled={deletion.isPending} onClick={() => {
            const prompt = pending
              ? "Permanently delete this verified account and reader data, including book access? This cannot be undone."
              : "Only queue this request after verifying an email request from the account owner.";
            if (window.prompt(prompt + " Type the registered email to confirm: " + customer.email) === customer.email) {
              deletion.mutate(customer);
            }
          }}>{pending ? "Complete deletion" : "Record verified request"}</Button>
        </div>;
      },
    },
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
        data={[...(data ?? [])].sort((a,b) => Number(!!b.deletionRequestedAt) - Number(!!a.deletionRequestedAt))}
        searchPlaceholder="Search customer email..."
        emptyMessage="No customer accounts registered yet."
      />
    </div>
  );
}
