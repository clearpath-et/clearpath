"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useLanguage } from "@/components/i18n/language-provider";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge } from "@/components/ui/status-badge";
import { formatBothCalendars } from "@/lib/ethiopianDate";
import {
  findCurrentRequest,
  formatSubmittedAt,
  loadMyRequests,
  requestBadgeStatus,
  requestHref,
  requestTypeLabel,
  type ClearanceRequestView,
} from "@/lib/request";

export function RequestHistory() {
  const { t } = useLanguage();
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [requests, setRequests] = useState<ClearanceRequestView[]>([]);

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
      setRequests(sortHistory(mine.requests));
      setErrorMessage(null);
      setLoading(false);
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, []);

  if (loading) {
    return (
      <Card className="flex flex-col gap-3">
        <Skeleton className="h-4 w-28" />
        <Skeleton className="h-8 w-48" />
        <Skeleton className="h-16 w-full" />
        <Skeleton className="h-16 w-full" />
      </Card>
    );
  }

  if (errorMessage) {
    return (
      <EmptyState
        title="Could not load your history"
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

  if (requests.length === 0) {
    return (
      <EmptyState
        title="No requests yet"
        detail="When you submit a clearance request, it will appear here with the year, status, and date."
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

  const current = findCurrentRequest(requests);

  return (
    <div className="flex flex-col gap-4">
      <header>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">{t("nav.history")}</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Your requests</h1>
        <p className="mt-1.5 max-w-xl text-sm leading-relaxed text-muted">
          Open a request to see the office steps. The current request is marked so older years stay
          easy to find.
        </p>
      </header>

      <ul className="flex flex-col gap-3">
        {requests.map((request) => {
          const isCurrent = current?.id === request.id;
          const submitted =
            formatBothCalendars(request.submittedAt) ?? formatSubmittedAt(request.submittedAt);
          return (
            <li key={request.id}>
              <Link
                href={requestHref(request.id)}
                className={`flex flex-col gap-3 rounded-2xl border bg-surface p-4 transition hover:border-primary/40 sm:flex-row sm:items-center sm:justify-between sm:p-5 ${
                  isCurrent ? "border-primary/40" : "border-line"
                }`}
              >
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <p className="text-base font-semibold tracking-tight text-ink">
                      {requestTypeLabel(request.type)} · {request.academicYear}
                    </p>
                    {isCurrent ? (
                      <span className="rounded-full bg-primary/10 px-2.5 py-0.5 text-xs font-semibold text-primary">
                        Current
                      </span>
                    ) : null}
                  </div>
                  <p className="mt-1 text-sm text-muted">
                    {submitted ? submitted : "Date not recorded"}
                  </p>
                </div>
                <StatusBadge status={requestBadgeStatus(request.status)} />
              </Link>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

function sortHistory(requests: ClearanceRequestView[]): ClearanceRequestView[] {
  return [...requests].sort((left, right) => {
    const leftTime = Date.parse(left.submittedAt ?? "") || 0;
    const rightTime = Date.parse(right.submittedAt ?? "") || 0;
    if (rightTime !== leftTime) return rightTime - leftTime;
    return right.id - left.id;
  });
}
