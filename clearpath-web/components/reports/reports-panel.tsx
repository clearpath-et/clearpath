"use client";

import { useEffect, useState } from "react";
import { PendingChart } from "@/components/reports/pending-chart";
import { ReportCards } from "@/components/reports/report-cards";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { loadReportSummary, type ReportSummary } from "@/lib/reports";

type Phase = "loading" | "ready" | "error";

export function ReportsPanel() {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [summary, setSummary] = useState<ReportSummary | null>(null);

  useEffect(() => {
    let active = true;
    loadReportSummary()
      .then((data) => {
        if (!active) return;
        setSummary(data);
        setPhase("ready");
      })
      .catch(() => {
        if (!active) return;
        setSummary(null);
        setPhase("error");
      });
    return () => {
      active = false;
    };
  }, [attempt]);

  if (phase === "loading") {
    return (
      <div className="space-y-4" aria-busy="true" aria-live="polite">
        <p className="sr-only">Loading the report</p>
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          <Skeleton className="h-24" />
          <Skeleton className="h-24" />
          <Skeleton className="h-24" />
          <Skeleton className="h-24" />
        </div>
        <Skeleton className="h-56" />
      </div>
    );
  }

  if (phase === "error" || summary === null) {
    return (
      <EmptyState
        title="Could not load the report"
        detail="The summary API did not answer. Try again in a moment."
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

  return (
    <div className="space-y-4">
      <ReportCards summary={summary} />
      <PendingChart offices={summary.offices} />
    </div>
  );
}
