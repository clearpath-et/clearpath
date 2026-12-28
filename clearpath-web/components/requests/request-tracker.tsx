"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge, type RequestStatus } from "@/components/ui/status-badge";
import {
  downloadCertificatePdf,
  loadClearanceRequest,
  type ClearanceRequestDetail,
  type ClearanceRequestStatus,
  type ClearanceStepStatus,
} from "@/lib/requests";

type Phase = "loading" | "ready" | "error";

const TYPE_LABEL: Record<string, string> = {
  "semester-end": "Semester end",
  graduation: "Graduation",
  withdrawal: "Withdrawal",
};

const REQUEST_STATUS_LABEL: Record<ClearanceRequestStatus, string> = {
  DRAFT: "Draft",
  SUBMITTED: "Submitted",
  IN_PROGRESS: "In progress",
  READY_FOR_REGISTRAR: "Ready for registrar",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
};

function toBadgeStatus(status: ClearanceStepStatus): RequestStatus {
  switch (status) {
    case "APPROVED":
      return "approved";
    case "REJECTED":
      return "rejected";
    default:
      return "pending";
  }
}

export function RequestTracker({ requestId }: { requestId: number }) {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [errorMessage, setErrorMessage] = useState("Could not load the clearance request.");
  const [detail, setDetail] = useState<ClearanceRequestDetail | null>(null);
  const [downloading, setDownloading] = useState(false);
  const [downloadError, setDownloadError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    loadClearanceRequest(requestId)
      .then((data) => {
        if (!active) return;
        setDetail(data);
        setPhase("ready");
      })
      .catch((error: unknown) => {
        if (!active) return;
        setDetail(null);
        setErrorMessage(
          error instanceof Error ? error.message : "Could not load the clearance request.",
        );
        setPhase("error");
      });
    return () => {
      active = false;
    };
  }, [requestId, attempt]);

  if (phase === "loading") {
    return (
      <div className="space-y-4" aria-busy="true" aria-live="polite">
        <p className="sr-only">Loading clearance request</p>
        <Skeleton className="h-28" />
        <Skeleton className="h-64" />
      </div>
    );
  }

  if (phase === "error" || detail === null) {
    return (
      <EmptyState
        title="Could not load this request"
        detail={errorMessage}
        action={
          <Button
            onClick={() => {
              setPhase("loading");
              setAttempt((value) => value + 1);
            }}
          >
            Try again
          </Button>
        }
      />
    );
  }

  const isCompleted = detail.status === "COMPLETED";
  const certificate = isCompleted ? detail.certificate : null;
  const typeLabel = TYPE_LABEL[detail.type] ?? detail.type;
  const statusLabel = REQUEST_STATUS_LABEL[detail.status] ?? detail.status;

  async function handleDownload() {
    if (!certificate) return;
    setDownloading(true);
    setDownloadError(null);
    try {
      await downloadCertificatePdf(certificate.id, certificate.verificationCode);
    } catch (error: unknown) {
      setDownloadError(
        error instanceof Error ? error.message : "Could not download the certificate PDF.",
      );
    } finally {
      setDownloading(false);
    }
  }

  return (
    <div className="space-y-4">
      <Card>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-muted">
              {detail.studentName} · {detail.universityId}
            </p>
            <h1 className="mt-1 text-2xl font-semibold tracking-tight text-ink">
              {typeLabel} · {detail.academicYear}
            </h1>
          </div>
          <span
            className={`inline-flex min-h-8 items-center rounded-full px-3 text-sm font-medium ${
              isCompleted
                ? "bg-approved/10 text-approved"
                : detail.status === "CANCELLED"
                  ? "bg-rejected/10 text-rejected"
                  : "bg-pending/10 text-pending"
            }`}
          >
            {statusLabel}
          </span>
        </div>
      </Card>

      {isCompleted && certificate !== null && (
        <Card className="border-approved/30">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p className="text-xs font-medium tracking-[0.18em] text-approved uppercase">
                Certificate ready
              </p>
              <p className="mt-1 text-sm text-muted">Verification code</p>
              <p
                data-testid="verification-code"
                className="mt-1 font-mono text-xl font-semibold tracking-wider text-ink"
              >
                {certificate.verificationCode}
              </p>
            </div>
            <Button onClick={handleDownload} disabled={downloading}>
              {downloading ? "Downloading..." : "Download certificate"}
            </Button>
          </div>
          {downloadError && (
            <p role="alert" className="mt-3 text-sm text-rejected">
              {downloadError}
            </p>
          )}
        </Card>
      )}

      <Card>
        <h2 className="text-base font-semibold text-ink">Office steps</h2>
        <ul className="mt-4 divide-y divide-line">
          {detail.steps.map((step) => (
            <li key={step.id} className="py-3 first:pt-0 last:pb-0">
              <div className="flex items-center justify-between gap-3">
                <span className="text-sm font-medium text-ink">{step.officeName}</span>
                <StatusBadge status={toBadgeStatus(step.status)} />
              </div>
              {step.status === "REJECTED" && step.comment && (
                <p className="mt-1 text-sm text-rejected">Reason: {step.comment}</p>
              )}
            </li>
          ))}
          <li className="py-3 last:pb-0">
            <div className="flex items-center justify-between gap-3">
              <span className="text-sm font-medium text-ink">Registrar</span>
              <span
                className={`inline-flex min-h-8 items-center rounded-full px-3 text-sm font-medium ${
                  isCompleted ? "bg-approved/10 text-approved" : "bg-pending/10 text-pending"
                }`}
              >
                {isCompleted ? "Approved" : "Waiting"}
              </span>
            </div>
          </li>
        </ul>
      </Card>
    </div>
  );
}
