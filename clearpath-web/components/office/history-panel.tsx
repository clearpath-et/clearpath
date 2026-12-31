"use client";

import { useEffect, useMemo, useState } from "react";
import { useLanguage } from "@/components/i18n/language-provider";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { formatBothCalendars } from "@/lib/ethiopianDate";
import { officeLabel, statusLabel } from "@/lib/i18n";
import {
  HISTORY_QUEUE_PAGE_SIZE,
  loadOfficeQueue,
  type OfficeQueueEntry,
} from "@/lib/office-queue";
import {
  decidedQueueEntries,
  loadOfficeHistory,
  type OfficeHistory,
} from "@/lib/office-history";
import { requestTypeLabel } from "@/lib/request";

type Phase = "loading" | "ready" | "error";

export function HistoryPanel() {
  const { locale } = useLanguage();
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [loadError, setLoadError] = useState<string | null>(null);
  const [entries, setEntries] = useState<OfficeQueueEntry[]>([]);
  const [query, setQuery] = useState("");
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [history, setHistory] = useState<OfficeHistory | null>(null);
  const [historyError, setHistoryError] = useState<string | null>(null);
  const [historyLoading, setHistoryLoading] = useState(false);

  useEffect(() => {
    let active = true;
    loadOfficeQueue("", "ALL", 1, HISTORY_QUEUE_PAGE_SIZE).then((result) => {
      if (!active) return;
      if (!result.ok) {
        setLoadError(result.message);
        setPhase("error");
        return;
      }
      const decided = decidedQueueEntries(result.entries);
      setEntries(decided);
      setLoadError(null);
      setPhase("ready");
      setSelectedId((current) => {
        const next = current ?? decided[0]?.requestId ?? null;
        if (next != null) setHistoryLoading(true);
        return next;
      });
    });
    return () => {
      active = false;
    };
  }, [attempt]);

  useEffect(() => {
    if (selectedId == null) return;
    let active = true;
    loadOfficeHistory(selectedId).then((result) => {
      if (!active) return;
      setHistoryLoading(false);
      if (!result.ok) {
        setHistory(null);
        setHistoryError(result.message);
        return;
      }
      setHistory(result.history);
    });
    return () => {
      active = false;
    };
  }, [selectedId]);

  const visible = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle) return entries;
    return entries.filter(
      (entry) =>
        entry.studentName.toLowerCase().includes(needle) ||
        entry.universityId.toLowerCase().includes(needle),
    );
  }, [entries, query]);

  if (phase === "loading") {
    return (
      <div className="space-y-4" aria-busy="true" aria-live="polite">
        <p className="sr-only">Loading earlier decisions</p>
        <Skeleton className="h-24" />
        <Skeleton className="h-64" />
      </div>
    );
  }

  if (phase === "error") {
    return (
      <EmptyState
        title="Could not load history"
        detail={loadError ?? "The office queue did not answer. Try again in a moment."}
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
    <div className="grid gap-6 lg:grid-cols-[minmax(0,1.1fr)_minmax(0,0.9fr)]">
      <Card className="overflow-hidden p-0 sm:p-0">
        <div className="border-b border-line px-5 py-4 sm:px-6">
          <h2 className="text-lg font-semibold tracking-tight">Earlier decisions</h2>
          <p className="mt-1 text-sm text-muted">
            {entries.length} {entries.length === 1 ? "decision" : "decisions"} from this office
          </p>
          <label className="mt-4 block text-sm font-medium text-ink">
            Search
            <input
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Name or university ID"
              className="mt-1.5 min-h-11 w-full rounded-xl border border-line bg-surface px-3 text-sm outline-none focus:border-primary focus:ring-2 focus:ring-primary/20"
            />
          </label>
        </div>

        {visible.length === 0 ? (
          <div className="px-5 py-8 sm:px-6">
            <EmptyState
              title={entries.length === 0 ? "No earlier decisions" : "No matching students"}
              detail={
                entries.length === 0
                  ? "Approved and rejected steps will appear here after this office decides."
                  : "Try another name or university ID."
              }
            />
          </div>
        ) : (
          <ul>
            {visible.map((entry) => {
              const selected = selectedId === entry.requestId;
              return (
                <li key={entry.stepId} className="border-b border-line last:border-b-0">
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedId(entry.requestId);
                      setHistory(null);
                      setHistoryError(null);
                      setHistoryLoading(true);
                    }}
                    className={`flex w-full flex-col gap-1 px-5 py-4 text-left transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-primary sm:px-6 ${
                      selected ? "bg-primary/5" : "bg-surface"
                    }`}
                  >
                    <span className="flex flex-wrap items-center gap-2">
                      <span className="font-semibold text-ink">{entry.studentName}</span>
                      <span
                        className={`inline-flex min-h-7 items-center rounded-full px-2.5 text-xs font-medium ${
                          entry.status === "APPROVED"
                            ? "bg-approved/10 text-approved"
                            : "bg-rejected/10 text-rejected"
                        }`}
                      >
                        {entry.status === "APPROVED" ? "Approved" : "Rejected"}
                      </span>
                    </span>
                    <span className="text-sm text-muted">
                      {entry.universityId} · {requestTypeLabel(entry.requestType)} · {entry.academicYear}
                    </span>
                    {entry.comment ? (
                      <span className="text-sm text-ink">{entry.comment}</span>
                    ) : null}
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </Card>

      <Card>
        {selectedId == null ? (
          <EmptyState
            title="Pick a student"
            detail="Choose a decision on the left to see earlier notes for that student."
          />
        ) : historyLoading ? (
          <div className="space-y-3" aria-busy="true" aria-live="polite">
            <p className="sr-only">Loading this student history</p>
            <Skeleton className="h-8 w-48" />
            <Skeleton className="h-20" />
            <Skeleton className="h-20" />
          </div>
        ) : historyError ? (
          <EmptyState title="Could not load this student" detail={historyError} />
        ) : history ? (
          <div>
            <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
              {officeLabel(locale, null, history.officeName)}
            </p>
            <h2 className="mt-2 text-2xl font-semibold tracking-tight">{history.studentName}</h2>
            <p className="mt-1 text-sm text-muted">{history.universityId}</p>
            {history.decisions.length === 0 ? (
              <p className="mt-5 text-sm leading-relaxed text-muted">
                This office has no earlier approved or rejected steps for this student.
              </p>
            ) : (
              <ol className="mt-5 space-y-3">
                {history.decisions.map((decision) => {
                  const when = decision.decidedAt ? formatBothCalendars(decision.decidedAt) : null;
                  return (
                    <li
                      key={`${decision.requestId}-${decision.decidedAt ?? decision.status}`}
                      className={`rounded-2xl border border-line border-l-4 px-4 py-3 ${
                        decision.status === "APPROVED" ? "border-l-approved" : "border-l-rejected"
                      }`}
                    >
                      <p className="text-sm font-semibold text-ink">
                        {statusLabel(locale, decision.status === "APPROVED" ? "approved" : "rejected")} ·{" "}
                        {requestTypeLabel(decision.requestType)} {decision.academicYear}
                      </p>
                      {decision.comment ? (
                        <p className="mt-1 text-sm leading-relaxed text-ink">{decision.comment}</p>
                      ) : null}
                      <p className="mt-2 text-xs text-muted">
                        {decision.reviewerName ?? "Office staff"}
                        {when ? ` · ${when}` : ""}
                      </p>
                    </li>
                  );
                })}
              </ol>
            )}
          </div>
        ) : null}
      </Card>
    </div>
  );
}
