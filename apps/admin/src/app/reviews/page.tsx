"use client";

import React, { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CheckCircle, XCircle, Star } from "lucide-react";
import { adminFetch } from "@/lib/api";
import { Badge, Button, Card } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";

interface ReviewItem {
  id: string;
  bookId: string;
  reviewerName: string;
  verifiedPurchase: boolean;
  rating: number;
  title: string;
  body: string;
  moderationStatus: string;
}

export default function AdminReviewsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [status, setStatus] = useState("PENDING");
  const [pendingKey, setPendingKey] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ["admin-reviews", status],
    queryFn: async () =>
      (await adminFetch<ReviewItem[]>(`/admin/reviews/moderation?status=${status}`)).data ?? [],
  });

  const moderateMutation = useMutation({
    mutationFn: async ({ id, nextStatus }: { id: string; nextStatus: string }) => {
      setPendingKey(`${id}:${nextStatus}`);
      return adminFetch(`/admin/reviews/${id}/moderate`, {
        method: "POST",
        body: JSON.stringify({ status: nextStatus }),
      });
    },
    onSuccess: (res, vars) => {
      setPendingKey(null);
      if (res.success) {
        toast.success(`Review ${vars.nextStatus.toLowerCase()}`);
        qc.invalidateQueries({ queryKey: ["admin-reviews"] });
      } else {
        toast.error("Moderation failed", res.error?.message || "Unable to moderate review.");
      }
    },
    onError: () => {
      setPendingKey(null);
      toast.error("Request failed", "Unable to reach publishing server.");
    },
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-serif text-3xl font-bold text-ink">Review Moderation</h1>
          <p className="text-sm text-ink-secondary">
            Verify purchase eligibility and moderate reader reviews before public display.
          </p>
        </div>
        <div className="flex gap-1.5 flex-wrap">
          {["PENDING", "FLAGGED", "APPROVED", "REJECTED"].map((s) => (
            <Button
              key={s}
              variant={status === s ? "primary" : "outline"}
              size="sm"
              onClick={() => setStatus(s)}
            >
              {s}
            </Button>
          ))}
        </div>
      </div>

      {(data ?? []).length === 0 ? (
        <Card className="p-10 text-center text-sm text-ink-muted">
          No {status.toLowerCase()} reviews in queue.
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {(data ?? []).map((rev) => (
            <Card key={rev.id} className="p-5 space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-1">
                  <Star className="h-4 w-4 fill-gold text-gold" />
                  <span className="font-bold text-sm">{rev.rating}/5</span>
                </div>
                <Badge variant={rev.verifiedPurchase ? "success" : "warning"}>
                  {rev.verifiedPurchase ? "Verified Purchase" : "Unverified"}
                </Badge>
              </div>
              <h2 className="font-serif text-lg font-bold text-ink">{rev.title}</h2>
              <p className="text-sm text-ink-secondary">{rev.body}</p>
              <p className="text-xs text-ink-muted">&mdash; {rev.reviewerName}</p>
              <div className="flex gap-2 pt-2 border-t border-line">
                <Button
                  variant="primary"
                  size="sm"
                  loading={pendingKey === `${rev.id}:APPROVED`}
                  loadingText="Approving..."
                  onClick={() => moderateMutation.mutate({ id: rev.id, nextStatus: "APPROVED" })}
                >
                  <CheckCircle className="h-3.5 w-3.5" /> Approve
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  loading={pendingKey === `${rev.id}:REJECTED`}
                  loadingText="Rejecting..."
                  onClick={() => moderateMutation.mutate({ id: rev.id, nextStatus: "REJECTED" })}
                >
                  <XCircle className="h-3.5 w-3.5 text-danger" /> Reject
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
