"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ProgressTracker } from "@/components/student/progress-tracker";
import { TrackerSkeleton } from "@/components/student/tracker-skeleton";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import {
  findCurrentRequest,
  loadMyRequests,
  loadRequest,
  type ClearanceRequestView,
} from "@/lib/request";

export function RequestTracker() {
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [requests, setRequests] = useState<ClearanceRequestView[]>([]);
  const [request, setRequest] = useState<ClearanceRequestView | null>(null);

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
    <Card>
      <ProgressTracker request={request} otherRequests={requests} />
    </Card>
  );
}
