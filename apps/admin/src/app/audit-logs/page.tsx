"use client";

import React from "react";
import { useQuery } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { adminFetch } from "@/lib/api";
import { DataTable } from "@/components/tables/data-table";
import { Badge } from "@/components/ui/primitives";
import { formatDateShort } from "@/lib/utils";

interface AuditLogItem {
  id: string;
  actorType: string;
  actorId: string;
  action: string;
  resourceType: string;
  summary: string;
  createdAt: string;
}

export default function AdminAuditLogsPage() {
  const { data } = useQuery({
    queryKey: ["admin-audit-logs"],
    queryFn: async () => (await adminFetch<AuditLogItem[]>("/admin/audit-logs")).data ?? [],
  });

  const columns: ColumnDef<AuditLogItem, unknown>[] = [
    {
      accessorKey: "action",
      header: "Action",
      cell: ({ row }) => <Badge variant="royal">{row.original.action}</Badge>,
    },
    { accessorKey: "actorType", header: "Actor" },
    { accessorKey: "resourceType", header: "Resource" },
    { accessorKey: "summary", header: "Summary" },
    {
      accessorKey: "createdAt",
      header: "Timestamp",
      cell: ({ row }) => formatDateShort(row.original.createdAt),
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-bold text-ink">Security &amp; Audit Logs</h1>
        <p className="text-sm text-ink-secondary">
          Immutable log of admin operations, Razorpay verifications, device approvals, and content access.
        </p>
      </div>

      <DataTable
        columns={columns}
        data={data ?? []}
        searchPlaceholder="Filter audit logs by action or summary..."
        emptyMessage="No audit logs loaded."
      />
    </div>
  );
}
