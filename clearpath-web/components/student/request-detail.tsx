"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { RequestSteps } from "@/components/student/request-steps";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge } from "@/components/ui/status-badge";
import {
  formatRequestStatus,
  formatSubmittedAt,
  loadRequest,
  requestBadgeStatus,
  requestTypeLabel,
  type ClearanceRequestView,
} from "@/lib/request";

export function RequestDetail({ requestId }: { requestId: string }) {
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [request, setRequest] = useState<ClearanceRequestView | null>(null);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      const result = await loadRequest(requestId);
      if (cancelled) return;
      if (result.ok) {
        setRequest(result.request);
        setErrorMessage(null);
      } else {
        setRequest(null);
        setErrorMessage(result.message);
      }
      setLoading(false);
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, [requestId]);

  if (loading) {
    return (
      <Card className="flex flex-col gap-3">
        <Skeleton className="h-4 w-24" />
        <Skeleton className="h-8 w-56" />
        <Skeleton className="h-11 w-full" />
        <Skeleton className="h-11 w-full" />
      </Card>
    );
  }

  if (!request) {
    return (
      <EmptyState
        title="Could not open this request"
        detail={errorMessage ?? "That clearance request was not found."}
        action={
          <Link
            href="/student/requests"
            className="inline-flex min-h-11 items-center rounded-full px-5 text-sm font-medium text-primary hover:underline"
          >
            Back to tracker
          </Link>
        }
      />
    );
  }

  const submitted = formatSubmittedAt(request.submittedAt);

  return (
    <Card className="overflow-hidden">
      <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Request</p>
        <div className="mt-2 flex flex-wrap items-start justify-between gap-3">
          <h1 className="text-2xl font-semibold tracking-tight sm:text-3xl">
            {requestTypeLabel(request.type)} · {request.academicYear}
          </h1>
          <StatusBadge status={requestBadgeStatus(request.status)} />
        </div>
        <p className="mt-1.5 max-w-xl text-sm leading-relaxed text-muted">
          {formatRequestStatus(request.status)}
          {submitted ? ` · Submitted ${submitted}` : ""}
        </p>
      </div>

      <RequestSteps request={request} />

      <div className="mt-5 flex flex-col gap-3 sm:flex-row sm:items-center">
        <Link
          href="/student/requests"
          className="inline-flex min-h-11 items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
        >
          Back to tracker
        </Link>
        <Link href="/student" className="text-center text-sm font-medium text-primary hover:underline sm:text-left">
          Student home
        </Link>
      </div>
    </Card>
  );
}
