"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ProgressTracker } from "@/components/student/progress-tracker";
import { TrackerSkeleton } from "@/components/student/tracker-skeleton";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { loadRequest, type ClearanceRequestView } from "@/lib/request";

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
      <Card>
        <TrackerSkeleton />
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

  return (
    <Card>
      <ProgressTracker request={request} />
      <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:items-center">
        <Link
          href="/student/requests"
          className="inline-flex min-h-11 items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
        >
          Back to tracker
        </Link>
        <Link
          href="/student"
          className="text-center text-sm font-medium text-primary hover:underline sm:text-left"
        >
          Student home
        </Link>
      </div>
    </Card>
  );
}
