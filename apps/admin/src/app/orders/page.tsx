"use client";

import React, { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { RotateCcw } from "lucide-react";
import { adminFetch } from "@/lib/api";
import { DataTable } from "@/components/tables/data-table";
import { Badge, Button } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { formatDateShort, formatMoneyMinor } from "@/lib/utils";

interface AdminOrder {
  id: string;
  orderNumber: string;
  userId: string;
  grandTotalMinor: number;
  currency: string;
  status: string;
  invoiceNumber?: string;
  createdAt: string;
}

export default function AdminOrdersPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [refundingOrderId, setRefundingOrderId] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ["admin-orders"],
    queryFn: async () => (await adminFetch<AdminOrder[]>("/admin/orders")).data ?? [],
  });

  const refundMutation = useMutation({
    mutationFn: async (orderId: string) => {
      setRefundingOrderId(orderId);
      return adminFetch(`/admin/orders/${orderId}/refund`, {
        method: "POST",
        body: JSON.stringify({ reason: "Admin console refund" }),
      });
    },
    onSuccess: (res) => {
      setRefundingOrderId(null);
      if (res.success) {
        toast.success("Refund issued", "Order refunded and entitlement revoked.");
        qc.invalidateQueries({ queryKey: ["admin-orders"] });
      } else {
        toast.error("Refund failed", res.error?.message || "Unable to process refund.");
      }
    },
    onError: () => {
      setRefundingOrderId(null);
      toast.error("Request failed", "Unable to reach publishing server.");
    },
  });

  const columns: ColumnDef<AdminOrder, unknown>[] = [
    { accessorKey: "orderNumber", header: "Order #" },
    {
      accessorKey: "invoiceNumber",
      header: "Invoice",
      cell: ({ row }) => row.original.invoiceNumber || "—",
    },
    {
      accessorKey: "grandTotalMinor",
      header: "Total",
      cell: ({ row }) => formatMoneyMinor(row.original.grandTotalMinor, row.original.currency || "INR"),
    },
    {
      accessorKey: "status",
      header: "Status",
      cell: ({ row }) => {
        const s = row.original.status;
        const v = s === "PAID" ? "success" : s === "REFUNDED" || s === "FAILED" ? "danger" : "warning";
        return <Badge variant={v}>{s}</Badge>;
      },
    },
    {
      accessorKey: "createdAt",
      header: "Date",
      cell: ({ row }) => formatDateShort(row.original.createdAt),
    },
    {
      id: "actions",
      header: "Actions",
      cell: ({ row }) =>
        row.original.status === "PAID" ? (
          <Button
            variant="outline"
            size="sm"
            loading={refundingOrderId === row.original.id}
            loadingText="Refunding..."
            onClick={() => refundMutation.mutate(row.original.id)}
          >
            <RotateCcw className="h-3.5 w-3.5 text-danger" /> Issue Refund
          </Button>
        ) : null,
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">Orders &amp; Payments</h1>
        <p className="text-sm text-ink-secondary">
          Track Razorpay orders, invoices, payment reconciliation, and refunds (refunding automatically revokes book entitlements).
        </p>
      </div>

      <DataTable
        columns={columns}
        data={data ?? []}
        searchPlaceholder="Search by order number or invoice..."
        emptyMessage="No orders placed yet."
      />
    </div>
  );
}
