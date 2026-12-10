"use client";

import React from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import {
  BookOpen,
  Users,
  ShoppingCart,
  IndianRupee,
  Smartphone,
  MessageSquare,
  ArrowRight,
  AlertCircle,
} from "lucide-react";
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from "recharts";
import { adminFetch } from "@/lib/api";
import { Badge, Button, Card } from "@/components/ui/primitives";
import { formatMoneyMinor, formatDateShort } from "@/lib/utils";

interface DashboardSummary {
  totalBooks: number;
  publishedBooks: number;
  draftBooks: number;
  totalUsers: number;
  activeUsers: number;
  totalOrders: number;
  paidOrders: number;
  successfulPayments: number;
  totalRevenueMinor: number;
  pendingDeviceRequests: number;
  recentOrders: {
    id: string;
    orderNumber: string;
    grandTotalMinor: number;
    currency: string;
    status: string;
    createdAt: string;
  }[];
  pendingReviews: { id: string; title: string; rating: number }[];
}

export default function AdminDashboardPage() {
  const { data, isLoading } = useQuery({
    queryKey: ["admin-dashboard-summary"],
    queryFn: async () => {
      const res = await adminFetch<DashboardSummary>("/admin/dashboard/summary");
      return res;
    },
  });

  const summary = data?.data;
  const backendOffline = data && !data.success;

  const kpis = [
    {
      label: "Total Revenue",
      value: summary ? formatMoneyMinor(summary.totalRevenueMinor) : "—",
      sub: summary ? `${summary.successfulPayments} verified payments` : "Awaiting API",
      icon: IndianRupee,
      color: "text-crimson",
    },
    {
      label: "Catalog Titles",
      value: summary ? String(summary.totalBooks) : "—",
      sub: summary ? `${summary.publishedBooks} published / ${summary.draftBooks} draft` : "Awaiting API",
      icon: BookOpen,
      color: "text-royal",
    },
    {
      label: "Active Customers",
      value: summary ? String(summary.activeUsers) : "—",
      sub: summary ? `${summary.totalUsers} total registered` : "Awaiting API",
      icon: Users,
      color: "text-gold",
    },
    {
      label: "Pending Device Requests",
      value: summary ? String(summary.pendingDeviceRequests) : "—",
      sub: "1-device transfer queue",
      icon: Smartphone,
      color: "text-crimson",
    },
  ];

  const catalogDistribution = summary
    ? [
        { name: "Published", count: summary.publishedBooks },
        { name: "Drafts", count: summary.draftBooks },
        { name: "Paid Orders", count: summary.paidOrders },
        { name: "Pending Devices", count: summary.pendingDeviceRequests },
      ]
    : [
        { name: "Published", count: 0 },
        { name: "Drafts", count: 0 },
        { name: "Paid Orders", count: 0 },
        { name: "Pending Devices", count: 0 },
      ];

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-serif text-3xl font-bold text-ink">
            Publishing Operations Dashboard
          </h1>
          <p className="text-sm text-ink-secondary">
            Live backend telemetry for pathologyprasunna.com &amp; the JSS mobile ecosystem.
          </p>
        </div>
        <div className="flex gap-2">
          <Link href="/books/new">
            <Button variant="primary" size="md">
              + Publish New Book
            </Button>
          </Link>
          <Link href="/device-requests">
            <Button variant="outline" size="md">
              Device Queue
            </Button>
          </Link>
        </div>
      </div>

      {backendOffline && (
        <div className="rounded-xl border border-warning/40 bg-warning/10 p-4 text-sm text-ink flex items-start gap-3">
          <AlertCircle className="h-5 w-5 text-warning shrink-0 mt-0.5" />
          <div>
            <p className="font-semibold">
              {data?.error?.code === "HTTP_401" || data?.error?.code === "HTTP_403"
                ? "Administrator authentication required"
                : "Backend API not connected"}
            </p>
            <p className="text-xs text-ink-secondary mt-0.5">
              Sign in with your MFA-protected administrator account (or start the Phase 3 Spring Boot backend on port 8080) to view live database metrics. No synthetic numbers are fabricated.
            </p>
          </div>
        </div>
      )}

      {/* KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {kpis.map((kpi) => {
          const Icon = kpi.icon;
          return (
            <Card key={kpi.label} className="p-5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wider text-ink-muted">
                  {kpi.label}
                </span>
                <Icon className={`h-5 w-5 ${kpi.color}`} />
              </div>
              <p className="font-serif text-3xl font-bold text-ink">
                {isLoading ? "..." : kpi.value}
              </p>
              <p className="text-xs text-ink-secondary">{kpi.sub}</p>
            </Card>
          );
        })}
      </div>

      {/* Charts + Queues */}
      <div className="grid gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-7 p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-serif text-lg font-bold text-ink">
              Platform Activity Snapshot
            </h2>
            <Badge variant="royal">Real-time Backend Data</Badge>
          </div>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={catalogDistribution}>
                <CartesianGrid strokeDasharray="3 3" opacity={0.2} />
                <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="count" fill="#9B1B24" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card className="lg:col-span-5 p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-serif text-lg font-bold text-ink flex items-center gap-2">
              <ShoppingCart className="h-4 w-4 text-crimson" /> Recent Orders
            </h2>
            <Link href="/orders" className="text-xs font-semibold text-royal hover:text-crimson">
              All Orders &rarr;
            </Link>
          </div>

          {summary && summary.recentOrders.length > 0 ? (
            <ul className="divide-y divide-line text-sm">
              {summary.recentOrders.map((o) => (
                <li key={o.id} className="py-2.5 flex items-center justify-between">
                  <div>
                    <p className="font-semibold text-ink">{o.orderNumber}</p>
                    <p className="text-xs text-ink-muted">{formatDateShort(o.createdAt)}</p>
                  </div>
                  <div className="text-right">
                    <p className="font-semibold text-ink">
                      {formatMoneyMinor(o.grandTotalMinor, o.currency)}
                    </p>
                    <Badge variant={o.status === "PAID" ? "success" : "default"}>
                      {o.status}
                    </Badge>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-sm text-ink-muted py-8 text-center">
              No recent orders recorded yet.
            </p>
          )}

          <div className="border-t border-line pt-4 flex items-center justify-between text-xs">
            <span className="flex items-center gap-1.5 text-ink-secondary">
              <MessageSquare className="h-4 w-4 text-gold" />
              Pending Review Moderation: <strong>{summary?.pendingReviews?.length ?? 0}</strong>
            </span>
            <Link href="/reviews" className="text-royal font-semibold inline-flex items-center gap-1">
              Moderate <ArrowRight className="h-3 w-3" />
            </Link>
          </div>
        </Card>
      </div>
    </div>
  );
}
