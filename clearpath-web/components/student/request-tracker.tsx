"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ProgressTracker } from "@/components/student/progress-tracker";
import { TrackerSkeleton } from "@/components/student/tracker-skeleton";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Toast } from "@/components/ui/toast";
import {
  findCurrentRequest,
  loadMyRequests,
  loadRequest,
  type ClearanceRequestView,
} from "@/lib/request";
import { applyRecheckToRequest, type RecheckedStep } from "@/lib/step-recheck";

type TrackerToast = {
  id: number;
  title: string;
  message: string;
};

export function RequestTracker() {
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [requests, setRequests] = useState<ClearanceRequestView[]>([]);
  const [request, setRequest] = useState<ClearanceRequestView | null>(null);
  const [toast, setToast] = useState<TrackerToast | null>(null);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      const mine = await loadMyRequests();
      if (cancelled) return;

      if (!mine.ok) {
        setErrorMessage(mine.message);
        setLoading(false);
        return;
      }

      setRequests(mine.requests);
      const current = findCurrentRequest(mine.requests);
      if (!current) {
        setRequest(null);
        setErrorMessage(null);
        setLoading(false);
        return;
      }

      const detail = await loadRequest(String(current.id));
      if (cancelled) return;
      if (detail.ok) {
        setRequest(detail.request);
        setErrorMessage(null);
      } else {
        setRequest(null);
        setErrorMessage(detail.message);
      }
      setLoading(false);
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (!toast) return;
    const timer = window.setTimeout(() => {
      setToast((current) => (current?.id === toast.id ? null : current));
    }, 5000);
    return () => window.clearTimeout(timer);
  }, [toast]);

  function handleRechecked(officeName: string, recheck: RecheckedStep) {
    setRequest((current) => (current ? applyRecheckToRequest(current, recheck) : current));
    setToast({
      id: Date.now(),
      title: `Sent back to ${officeName}`,
      message: "This step is pending review again. Other offices were not changed.",
    });
  }

  function handleCancelled(updated: ClearanceRequestView) {
    setRequest(updated);
    setRequests((current) =>
      current.map((item) => (item.id === updated.id ? updated : item)),
    );
    setToast({
      id: Date.now(),
      title: "Request cancelled",
      message: "This clearance request has been cancelled.",
    });
  }

  if (loading) {
    return (
      <Card>
        <TrackerSkeleton />
      </Card>
    );
  }

  if (errorMessage) {
    return (
      <EmptyState
        title="Could not load the tracker"
        detail={errorMessage}
        action={
          <Link
            href="/student"
            className="inline-flex min-h-11 items-center rounded-full px-5 text-sm font-medium text-primary hover:underline"
          >
            Back to home
          </Link>
        }
      />
    );
  }

  if (!request) {
    return (
      <EmptyState
        title="Nothing to track yet"
        detail="Submit a clearance request and each office will show up here as pending, approved, or rejected."
        action={
          <Link
            href="/student/new"
            className="inline-flex min-h-11 items-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
          >
            Start a request
          </Link>
        }
      />
    );
  }

  return (
    <>
      <Card>
        <ProgressTracker
          request={request}
          otherRequests={requests}
          onRechecked={handleRechecked}
          onCancelled={handleCancelled}
        />
      </Card>
      {toast ? (
        <div className="fixed inset-x-4 bottom-4 z-40 sm:left-auto sm:right-6 sm:w-[24rem]">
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
