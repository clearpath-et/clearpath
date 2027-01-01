"use client";

import { useEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { useLanguage } from "@/components/i18n/language-provider";
import { StepDecisionDialog } from "@/components/home/step-decision-dialog";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { LoadError } from "@/components/ui/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge, type RequestStatus } from "@/components/ui/status-badge";
import { Toast } from "@/components/ui/toast";
import { officeLabel } from "@/lib/i18n";
import { formatSubmittedAt, requestTypeLabel } from "@/lib/request";
import {
  DEFAULT_QUEUE_PAGE_SIZE,
  loadOfficeQueue,
  queuePageCount,
  type OfficeQueueEntry,
  type QueueStatus,
} from "@/lib/office-queue";
import {
  type StepDecisionMode,
  type StepDecisionPayload,
} from "@/lib/step-decision";

type ActiveDecision = {
  entry: OfficeQueueEntry;
  mode: StepDecisionMode;
};

type QueueToast = {
  id: number;
  tone: "success" | "info" | "error";
  title: string;
  message: string;
};

export function OfficeQueue() {
  const { user } = useAuth();
  const { locale } = useLanguage();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<QueueStatus>("PENDING");
  const [filters, setFilters] = useState({ search: "", status: "PENDING" as QueueStatus });
  const [page, setPage] = useState(1);
  const [reloadToken, setReloadToken] = useState(0);
  const [entries, setEntries] = useState<OfficeQueueEntry[]>([]);
  const [total, setTotal] = useState(0);
  const [pageSize, setPageSize] = useState(DEFAULT_QUEUE_PAGE_SIZE);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [activeDecision, setActiveDecision] = useState<ActiveDecision | null>(null);
  const [toast, setToast] = useState<QueueToast | null>(null);

  useEffect(() => {
    let cancelled = false;

    loadOfficeQueue(filters.search, filters.status, page, DEFAULT_QUEUE_PAGE_SIZE).then((result) => {
      if (cancelled) return;
      if (result.ok) {
        if (result.entries.length === 0 && result.page > 1 && result.total > 0) {
          setPage(result.page - 1);
          return;
        }
        setEntries(result.entries);
        setTotal(result.total);
        setPage(result.page);
        setPageSize(result.pageSize);
        setErrorMessage(null);
      } else {
        setErrorMessage(result.message);
      }
      setLoading(false);
    });

    return () => {
      cancelled = true;
    };
  }, [filters, page, reloadToken]);

  useEffect(() => {
    if (!toast || toast.tone === "error") return;
    const timer = window.setTimeout(() => {
      setToast((current) => (current?.id === toast.id ? null : current));
    }, 5000);
    return () => window.clearTimeout(timer);
  }, [toast]);

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setErrorMessage(null);
    setPage(1);
    setFilters({ search: search.trim(), status });
  }

  function clearFilters() {
    setSearch("");
    setStatus("PENDING");
    setLoading(true);
    setErrorMessage(null);
    setPage(1);
    setFilters({ search: "", status: "PENDING" });
  }

  function goToPage(nextPage: number) {
    setLoading(true);
    setErrorMessage(null);
    setPage(nextPage);
  }

  function retryLoad() {
    setLoading(true);
    setErrorMessage(null);
    setReloadToken(Date.now());
  }

  function openDecision(entry: OfficeQueueEntry, mode: StepDecisionMode) {
    setActiveDecision({ entry, mode });
  }

  function handleDecided(
    entry: OfficeQueueEntry,
    mode: StepDecisionMode,
    decision: StepDecisionPayload,
  ) {
    setActiveDecision(null);
    setLoading(true);
    setReloadToken(Date.now());

    if (mode === "approve") {
      const ready = decision.requestStatus === "READY_FOR_REGISTRAR";
      setToast({
        id: Date.now(),
        tone: "success",
        title: `Approved ${entry.studentName}`,
        message: ready
          ? "All office steps are cleared. The request is now ready for the registrar."
          : filters.status === "PENDING"
            ? `${entry.officeName} step cleared and removed from your pending queue.`
            : `${entry.officeName} step marked approved.`,
      });
    } else {
      setToast({
        id: Date.now(),
        tone: "info",
        title: `Rejected ${entry.studentName}`,
        message:
          filters.status === "PENDING"
            ? "Your reason is saved and the step left your pending queue."
            : "Your reason is saved and visible to the student.",
      });
    }
  }

  const title = user?.role === "DEPARTMENT_HEAD"
    ? "Department queue"
    : `${user?.office?.name ?? "Office"} queue`;
  const isClearQueue = filters.status === "PENDING" && !filters.search;
  const pageCount = queuePageCount(total, pageSize);
  const rangeStart = total === 0 ? 0 : (page - 1) * pageSize + 1;
  const rangeEnd = Math.min(page * pageSize, total);

  return (
    <div className="flex flex-col gap-4">
      <Card>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
          {user?.role === "DEPARTMENT_HEAD" ? "Department head" : "Office"}
        </p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight">{title}</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          Search students by name or university ID, filter by status, and approve or reject pending
          steps directly from the queue.
        </p>
      </Card>

      <Card>
        <form
          onSubmit={applyFilters}
          className="grid gap-3 sm:grid-cols-[minmax(0,1fr)_12rem_auto_auto] sm:items-end"
        >
          <label className="block text-sm font-medium text-ink">
            Student name or university ID
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              maxLength={100}
              placeholder="e.g. UGR/1001/16"
              className="mt-1.5 min-h-11 w-full rounded-xl border border-line bg-surface px-3 text-sm outline-none focus:border-primary focus:ring-2 focus:ring-primary/20"
            />
          </label>
          <label className="block text-sm font-medium text-ink">
            Status
            <select
              value={status}
              onChange={(event) => {
                const selected = event.target.value;
                if (isQueueStatus(selected)) setStatus(selected);
              }}
              className="mt-1.5 min-h-11 w-full rounded-xl border border-line bg-surface px-3 text-sm outline-none focus:border-primary focus:ring-2 focus:ring-primary/20"
            >
              <option value="PENDING">Pending</option>
              <option value="APPROVED">Approved</option>
              <option value="REJECTED">Rejected</option>
              <option value="ALL">All statuses</option>
            </select>
          </label>
          <button
            type="submit"
            className="inline-flex min-h-11 items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white transition hover:bg-primary/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary"
          >
            Apply filters
          </button>
          <button
            type="button"
            onClick={clearFilters}
            className="inline-flex min-h-11 items-center justify-center rounded-full border border-line bg-surface px-5 text-sm font-medium text-ink transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary"
          >
            Clear
          </button>
        </form>
      </Card>

      <Card className="overflow-hidden">
        <div className="-mx-5 -mt-5 mb-5 flex items-center justify-between gap-3 border-b border-line bg-background/70 px-5 py-4 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6">
          <h2 className="font-semibold text-ink">
            {loading
              ? "Loading queue..."
              : errorMessage
                ? "Queue unavailable"
                : `${total} ${total === 1 ? "step" : "steps"}`}
          </h2>
          <span className="text-xs text-muted">
            {loading || errorMessage || total === 0
              ? "Page " + page
              : `Showing ${rangeStart}–${rangeEnd} of ${total}`}
          </span>
        </div>

        {loading ? (
          <div className="flex flex-col gap-3" aria-busy="true" aria-live="polite">
            <p className="sr-only">Loading the office queue</p>
            <Skeleton className="h-20 w-full rounded-2xl" />
            <Skeleton className="h-20 w-full rounded-2xl" />
            <Skeleton className="h-20 w-full rounded-2xl" />
          </div>
        ) : errorMessage ? (
          <LoadError title="Could not load the queue" detail={errorMessage} onRetry={retryLoad} />
        ) : entries.length === 0 ? (
          <EmptyState
            title={isClearQueue ? "No students are waiting." : "No matching steps"}
            detail={
              isClearQueue
                ? "When a student submits a request, the pending step for your office will appear here."
                : "Try another name or university ID, or clear the status filter to see the full queue."
            }
          />
        ) : (
          <>
            <ul className="flex flex-col gap-3 md:hidden">
              {entries.map((entry) => (
                <li key={entry.stepId}>
                  <QueueCard entry={entry} onDecide={openDecision} />
                </li>
              ))}
            </ul>
            <div className="hidden overflow-x-auto md:block">
              <table className="w-full min-w-[880px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-line text-xs uppercase tracking-wide text-muted">
                    <th className="pb-3 pr-4 font-medium">Student</th>
                    <th className="pb-3 pr-4 font-medium">Department</th>
                    <th className="pb-3 pr-4 font-medium">Request</th>
                    <th className="pb-3 pr-4 font-medium">Office</th>
                    <th className="pb-3 pr-4 font-medium">Status</th>
                    <th className="pb-3 pr-4 font-medium">Submitted</th>
                    <th className="pb-3 text-right font-medium">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {entries.map((entry) => (
                    <tr
                      key={entry.stepId}
                      className="border-b border-line transition-colors last:border-0 hover:bg-background/40"
                    >
                      <td className="py-4 pr-4">
                        <p className="font-medium text-ink">{entry.studentName}</p>
                        <p className="mt-1 text-xs tabular-nums text-muted">{entry.universityId}</p>
                      </td>
                      <td className="py-4 pr-4 text-ink">{entry.departmentName ?? "—"}</td>
                      <td className="py-4 pr-4 text-ink">
                        {requestTypeLabel(entry.requestType)} · {entry.academicYear}
                      </td>
                      <td className="py-4 pr-4 text-ink">
                        {officeLabel(locale, entry.officeType, entry.officeName)}
                      </td>
                      <td className="py-4 pr-4">
                        <QueueStatusBadge status={entry.status} />
                      </td>
                      <td className="py-4 pr-4 text-muted">
                        {formatSubmittedAt(entry.submittedAt) ?? "—"}
                      </td>
                      <td className="py-4 text-right">
                        {entry.status === "PENDING" ? (
                          <div className="inline-flex items-center justify-end gap-2">
                            <DecisionChipButton
                              tone="approve"
                              onClick={() => openDecision(entry, "approve")}
                              ariaLabel={`Approve ${entry.studentName}`}
                            >
                              Approve
                            </DecisionChipButton>
                            <DecisionChipButton
                              tone="reject"
                              onClick={() => openDecision(entry, "reject")}
                              ariaLabel={`Reject ${entry.studentName}`}
                            >
                              Reject
                            </DecisionChipButton>
                          </div>
                        ) : (
                          <p
                            className="ml-auto max-w-[14rem] truncate text-xs text-muted"
                            title={entry.comment ?? undefined}
                          >
                            {entry.comment ?? "No note recorded"}
                          </p>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <QueuePager
              page={page}
              pageCount={pageCount}
              onPrevious={() => goToPage(page - 1)}
              onNext={() => goToPage(page + 1)}
            />
          </>
        )}
      </Card>

      <StepDecisionDialog
        key={activeDecision ? `${activeDecision.entry.stepId}-${activeDecision.mode}` : "closed"}
        entry={activeDecision?.entry ?? null}
        initialMode={activeDecision?.mode ?? "approve"}
        onClose={() => setActiveDecision(null)}
        onDecided={handleDecided}
      />

      {toast ? (
        <div className="fixed inset-x-4 bottom-4 z-40 sm:left-auto sm:right-6 sm:w-[24rem]">
          <Toast
            tone={toast.tone}
            title={toast.title}
            message={toast.message}
            onDismiss={() => setToast(null)}
          />
        </div>
      ) : null}
    </div>
  );
}

function QueueCard({
  entry,
  onDecide,
}: {
  entry: OfficeQueueEntry;
  onDecide: (entry: OfficeQueueEntry, mode: StepDecisionMode) => void;
}) {
  const { locale } = useLanguage();
  return (
    <article className="rounded-2xl border border-line bg-surface px-4 py-4">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="font-medium text-ink">{entry.studentName}</p>
          <p className="mt-1 break-all text-sm tabular-nums text-muted">{entry.universityId}</p>
        </div>
        <QueueStatusBadge status={entry.status} />
      </div>
      <dl className="mt-4 grid grid-cols-2 gap-x-3 gap-y-3 text-sm">
        <div>
          <dt className="text-xs text-muted">Department</dt>
          <dd className="mt-0.5 font-medium text-ink">{entry.departmentName ?? "—"}</dd>
        </div>
        <div>
          <dt className="text-xs text-muted">Office</dt>
          <dd className="mt-0.5 font-medium text-ink">
            {officeLabel(locale, entry.officeType, entry.officeName)}
          </dd>
        </div>
        <div>
          <dt className="text-xs text-muted">Request</dt>
          <dd className="mt-0.5 font-medium text-ink">
            {requestTypeLabel(entry.requestType)} · {entry.academicYear}
          </dd>
        </div>
        <div>
          <dt className="text-xs text-muted">Submitted</dt>
          <dd className="mt-0.5 font-medium text-ink">{formatSubmittedAt(entry.submittedAt) ?? "—"}</dd>
        </div>
      </dl>
      {entry.status === "PENDING" ? (
        <div className="mt-4 grid grid-cols-2 gap-2 border-t border-line pt-3">
          <DecisionChipButton
            tone="approve"
            className="w-full"
            onClick={() => onDecide(entry, "approve")}
            ariaLabel={`Approve ${entry.studentName}`}
          >
            Approve
          </DecisionChipButton>
          <DecisionChipButton
            tone="reject"
            className="w-full"
            onClick={() => onDecide(entry, "reject")}
            ariaLabel={`Reject ${entry.studentName}`}
          >
            Reject
          </DecisionChipButton>
        </div>
      ) : entry.comment ? (
        <p className="mt-3 border-t border-line pt-3 text-xs leading-relaxed text-muted">
          Note: {entry.comment}
        </p>
      ) : null}
    </article>
  );
}

function DecisionChipButton({
  tone,
  onClick,
  ariaLabel,
  className = "",
  children,
}: {
  tone: StepDecisionMode;
  onClick: () => void;
  ariaLabel: string;
  className?: string;
  children: string;
}) {
  const toneClass =
    tone === "approve"
      ? "border-approved/30 bg-approved/8 text-approved hover:bg-approved hover:text-white focus-visible:outline-approved"
      : "border-rejected/30 bg-rejected/8 text-rejected hover:bg-rejected hover:text-white focus-visible:outline-rejected";
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={ariaLabel}
      className={`inline-flex min-h-11 items-center justify-center rounded-full border px-4 text-xs font-semibold transition focus-visible:outline-2 focus-visible:outline-offset-2 ${toneClass} ${className}`}
    >
      {children}
    </button>
  );
}

function QueuePager({
  page,
  pageCount,
  onPrevious,
  onNext,
}: {
  page: number;
  pageCount: number;
  onPrevious: () => void;
  onNext: () => void;
}) {
  return (
    <div className="mt-5 flex flex-col gap-3 border-t border-line pt-4 sm:flex-row sm:items-center sm:justify-between">
      <p className="text-sm text-muted">
        Page {page} of {pageCount}
      </p>
      <div className="flex gap-2">
        <button
          type="button"
          onClick={onPrevious}
          disabled={page <= 1}
          className="inline-flex min-h-11 items-center justify-center rounded-full border border-line bg-surface px-5 text-sm font-medium text-ink transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary disabled:cursor-not-allowed disabled:opacity-50"
        >
          Previous
        </button>
        <button
          type="button"
          onClick={onNext}
          disabled={page >= pageCount}
          className="inline-flex min-h-11 items-center justify-center rounded-full border border-line bg-surface px-5 text-sm font-medium text-ink transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary disabled:cursor-not-allowed disabled:opacity-50"
        >
          Next
        </button>
      </div>
    </div>
  );
}

function QueueStatusBadge({ status }: { status: OfficeQueueEntry["status"] }) {
  return <StatusBadge status={toBadgeStatus(status)} />;
}

function toBadgeStatus(status: OfficeQueueEntry["status"]): RequestStatus {
  switch (status) {
    case "APPROVED":
      return "approved";
    case "REJECTED":
      return "rejected";
    default:
      return "pending";
  }
}

function isQueueStatus(value: string): value is QueueStatus {
  return (
    value === "PENDING" ||
    value === "APPROVED" ||
    value === "REJECTED" ||
    value === "ALL"
  );
}
