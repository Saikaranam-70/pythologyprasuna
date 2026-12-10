"use client";

import React, { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Check, X, HelpCircle, Smartphone } from "lucide-react";
import { adminFetch } from "@/lib/api";
import { Badge, Button, Card, Input } from "@/components/ui/primitives";
import { useToast } from "@/components/ui/toast";
import { formatDateShort } from "@/lib/utils";

interface DeviceRequest {
  id: string;
  userId: string;
  existingDeviceId?: string;
  requestedDeviceId: string;
  requestedPlatform: string;
  requestedDeviceModel: string;
  reason: string;
  status: string;
  reviewNote?: string;
  createdAt: string;
}

export default function AdminDeviceRequestsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [filterStatus, setFilterStatus] = useState("PENDING");
  const [notes, setNotes] = useState<Record<string, string>>({});
  const [pendingActionKey, setPendingActionKey] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ["admin-device-requests", filterStatus],
    queryFn: async () =>
      (await adminFetch<DeviceRequest[]>(`/admin/device-requests?status=${filterStatus}`)).data ?? [],
  });

  const reviewMutation = useMutation({
    mutationFn: async ({ requestId, decision }: { requestId: string; decision: string }) => {
      setPendingActionKey(`${requestId}:${decision}`);
      return adminFetch(`/admin/device-requests/${requestId}/review`, {
        method: "POST",
        body: JSON.stringify({ decision, note: notes[requestId] || "" }),
      });
    },
    onSuccess: (res, vars) => {
      setPendingActionKey(null);
      if (res.success) {
        toast.success(`Device request ${vars.decision.toLowerCase()}`, "Customer sessions updated.");
        qc.invalidateQueries({ queryKey: ["admin-device-requests"] });
      } else {
        toast.error("Review failed", res.error?.message || "Unable to update device request.");
      }
    },
    onError: () => {
      setPendingActionKey(null);
      toast.error("Request failed", "Unable to reach publishing server.");
    },
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-serif text-3xl font-bold text-ink">
            Device Replacement Requests
          </h1>
          <p className="text-sm text-ink-secondary">
            Enforce 1 active JSS device per account. Approving automatically revokes the previous device and invalidates its refresh tokens.
          </p>
        </div>

        <div className="flex gap-1.5 flex-wrap">
          {["PENDING", "INFO_REQUESTED", "APPROVED", "REJECTED"].map((st) => (
            <Button
              key={st}
              variant={filterStatus === st ? "primary" : "outline"}
              size="sm"
              onClick={() => setFilterStatus(st)}
            >
              {st}
            </Button>
          ))}
        </div>
      </div>

      {(data ?? []).length === 0 ? (
        <Card className="p-10 text-center text-sm text-ink-muted">
          No {filterStatus.toLowerCase()} device replacement requests.
        </Card>
      ) : (
        <div className="space-y-4">
          {(data ?? []).map((req) => (
            <Card key={req.id} className="p-6 space-y-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                <div className="flex items-center gap-3">
                  <Smartphone className="h-5 w-5 text-crimson" />
                  <div>
                    <p className="font-serif text-lg font-bold text-ink">
                      {req.requestedDeviceModel} ({req.requestedPlatform})
                    </p>
                    <p className="text-xs text-ink-muted">
                      User: {req.userId} &bull; Existing Device: {req.existingDeviceId || "None"} &bull; {formatDateShort(req.createdAt)}
                    </p>
                  </div>
                </div>
                <Badge variant={req.status === "APPROVED" ? "success" : req.status === "REJECTED" ? "danger" : "warning"}>
                  {req.status}
                </Badge>
              </div>

              <div className="rounded-lg bg-canvas border border-line p-3 text-sm text-ink-secondary">
                <strong>Customer Reason:</strong> {req.reason}
              </div>

              {(req.status === "PENDING" || req.status === "INFO_REQUESTED") && (
                <div className="flex flex-col sm:flex-row gap-3 pt-1">
                  <Input
                    placeholder="Internal review note / verification message..."
                    value={notes[req.id] || ""}
                    onChange={(e) => setNotes((p) => ({ ...p, [req.id]: e.target.value }))}
                    className="flex-1"
                  />
                  <div className="flex flex-wrap gap-2">
                    <Button
                      variant="primary"
                      size="sm"
                      loading={pendingActionKey === `${req.id}:APPROVED`}
                      loadingText="Approving..."
                      onClick={() => reviewMutation.mutate({ requestId: req.id, decision: "APPROVED" })}
                    >
                      <Check className="h-4 w-4" /> Approve Transfer
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      loading={pendingActionKey === `${req.id}:INFO_REQUESTED`}
                      loadingText="Sending..."
                      onClick={() => reviewMutation.mutate({ requestId: req.id, decision: "INFO_REQUESTED" })}
                    >
                      <HelpCircle className="h-4 w-4" /> Request Info
                    </Button>
                    <Button
                      variant="danger"
                      size="sm"
                      loading={pendingActionKey === `${req.id}:REJECTED`}
                      loadingText="Rejecting..."
                      onClick={() => reviewMutation.mutate({ requestId: req.id, decision: "REJECTED" })}
                    >
                      <X className="h-4 w-4" /> Reject
                    </Button>
                  </div>
                </div>
              )}
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
