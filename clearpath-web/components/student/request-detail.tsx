"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { CancelRequest } from "@/components/student/cancel-request";
import { ProgressTracker } from "@/components/student/progress-tracker";
import { TrackerSkeleton } from "@/components/student/tracker-skeleton";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Toast } from "@/components/ui/toast";
import { loadRequest, type ClearanceRequestView } from "@/lib/request";
import { applyRecheckToRequest, type RecheckedStep } from "@/lib/step-recheck";

type DetailToast = {
  id: number;
  title: string;
  message: string;
};

export function RequestDetail({ requestId }: { requestId: string }) {
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [request, setRequest] = useState<ClearanceRequestView | null>(null);
  const [toast, setToast] = useState<DetailToast | null>(null);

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

  useEffect(() => {
    if (!toast) return;
    const timer = window.setTimeout(() => {
      setToast((current) => (current?.id === toast.id ? null : current));
    }, 5000);
    return () => window.clearTimeout(timer);
  }, [toast]);

  function handleCancelled(cancelled: ClearanceRequestView) {
    setRequest(cancelled);
    setToast({
      id: Date.now(),
      title: "Request cancelled",
      message: "This request is cancelled. You can submit a new one later.",
    });
  }

  function handleRechecked(officeName: string, recheck: RecheckedStep) {
    setRequest((current) => (current ? applyRecheckToRequest(current, recheck) : current));
    setToast({
      id: Date.now(),
      title: `Sent back to ${officeName}`,
      message: "This step is pending review again. Other offices were not changed.",
    });
  }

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
            Back to history
          </Link>
        }
      />
    );
  }

  return (
    <>
      <Card>
        <ProgressTracker request={request} onRechecked={handleRechecked} />
        <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:items-center">
          <CancelRequest request={request} onCancelled={handleCancelled} />
          <Link
            href="/student/requests"
            className="inline-flex min-h-11 items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
          >
            Back to history
          </Link>
          <Link
            href="/student"
            className="text-center text-sm font-medium text-primary hover:underline sm:text-left"
          >
            Student home
          </Link>
        </div>
      </Card>
      {toast ? (
        <div className="fixed inset-x-4 bottom-24 z-40 sm:bottom-4 sm:left-auto sm:right-6 sm:w-[24rem]">
          <Toast
            tone="success"
            title={toast.title}
            message={toast.message}
            onDismiss={() => setToast(null)}
          />
        </div>
      ) : null}
    </>
  );
}
