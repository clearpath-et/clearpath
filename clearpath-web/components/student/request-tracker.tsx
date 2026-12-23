"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge } from "@/components/ui/status-badge";
import {
  formatRequestStatus,
  loadMyRequests,
  requestBadgeStatus,
  requestHref,
  requestTypeLabel,
  type ClearanceRequestView,
} from "@/lib/request";

export function RequestTracker() {
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [requests, setRequests] = useState<ClearanceRequestView[]>([]);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      const mine = await loadMyRequests();
      if (cancelled) return;
      if (mine.ok) {
        setRequests(mine.requests);
        setErrorMessage(null);
      } else {
        setErrorMessage(mine.message);
      }
      setLoading(false);
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="flex flex-col gap-4">
      <Card className="overflow-hidden">
        <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Tracker</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Your requests</h1>
          <p className="mt-1.5 max-w-xl text-sm leading-relaxed text-muted">
            Open a request to see the four office steps. You can have one active request for each
            academic year.
          </p>
        </div>

        {loading ? (
          <div className="flex flex-col gap-3">
            <Skeleton className="h-16 w-full" />
            <Skeleton className="h-16 w-full" />
          </div>
        ) : errorMessage ? (
          <EmptyState title="Could not load requests" detail={errorMessage} />
        ) : requests.length === 0 ? (
          <EmptyState
            title="No requests yet"
            detail="Submit a clearance request and it will show up here with each office step."
            action={
              <Link
                href="/student/new"
                className="inline-flex min-h-11 items-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
              >
                New request
              </Link>
            }
          />
        ) : (
          <ul className="flex flex-col gap-3">
            {requests.map((request) => (
              <li key={request.id}>
                <Link
                  href={requestHref(request.id)}
                  className="flex min-h-11 items-center justify-between gap-3 rounded-2xl border border-line px-4 py-3 hover:bg-background"
                >
                  <span>
                    <span className="block text-sm font-medium text-ink">
                      {requestTypeLabel(request.type)} · {request.academicYear}
                    </span>
                    <span className="mt-1 block text-sm text-muted">
                      {formatRequestStatus(request.status)}
                    </span>
                  </span>
                  <StatusBadge status={requestBadgeStatus(request.status)} />
                </Link>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}
