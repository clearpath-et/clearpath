"use client";

import { useEffect, useState, type FormEvent } from "react";
import { FinalizeDialog } from "@/components/registrar/finalize-dialog";
import { RequestSteps } from "@/components/student/request-steps";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge } from "@/components/ui/status-badge";
import { Toast } from "@/components/ui/toast";
import { formatBothCalendars, formatCertificateDate } from "@/lib/ethiopianDate";
import {
  applyFinalizeToQueue,
  isRegistrarQueueStatus,
  loadRegistrarRequests,
  type FinalizeResult,
  type RegistrarQueueItem,
  type RegistrarQueueStatus,
} from "@/lib/registrar";
import {
  loadRequest,
  requestTypeLabel,
  type ClearanceRequestView,
} from "@/lib/request";

type QueueToast = {
  id: number;
  tone: "success" | "info" | "error";
  title: string;
  message: string;
};

type DetailOutcome = {
  requestId: number;
  reloadKey: number;
  result: Awaited<ReturnType<typeof loadRequest>>;
};

export function RegistrarQueue({
  initialStatus = "READY_FOR_REGISTRAR",
}: {
  initialStatus?: RegistrarQueueStatus;
}) {
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<RegistrarQueueStatus>(initialStatus);
  const [filters, setFilters] = useState({ search: "", status: initialStatus });
  const [reloadCount, setReloadCount] = useState(0);
  const [entries, setEntries] = useState<RegistrarQueueItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [detailReloadCount, setDetailReloadCount] = useState(0);
  const [detailOutcome, setDetailOutcome] = useState<DetailOutcome | null>(null);
  const [finalizingItem, setFinalizingItem] = useState<RegistrarQueueItem | null>(null);
  const [copiedCode, setCopiedCode] = useState<string | null>(null);
  const [toast, setToast] = useState<QueueToast | null>(null);

  useEffect(() => {
    let cancelled = false;

    loadRegistrarRequests(filters.search, filters.status).then((result) => {
      if (cancelled) return;
      if (result.ok) {
        setEntries(result.entries);
        setSelectedId((current) => {
          if (current !== null && result.entries.some((item) => item.requestId === current)) {
            return current;
          }
          return result.entries[0]?.requestId ?? null;
        });
      } else {
        setEntries([]);
        setSelectedId(null);
        setErrorMessage(result.message);
      }
      setLoading(false);
    });

    return () => {
      cancelled = true;
    };
  }, [filters, reloadCount]);

  const selectedItem =
    entries.find((item) => item.requestId === selectedId) ?? entries[0] ?? null;
  const activeRequestId = selectedItem?.requestId ?? null;

  useEffect(() => {
    if (activeRequestId === null) {
      return;
    }

    let cancelled = false;
    const targetId = activeRequestId;
    const reloadKey = detailReloadCount;

    loadRequest(String(targetId)).then((result) => {
      if (cancelled) return;
      setDetailOutcome({ requestId: targetId, reloadKey, result });
    });

    return () => {
      cancelled = true;
    };
  }, [activeRequestId, detailReloadCount]);

  const detailPhase:
    | { phase: "idle" }
    | { phase: "loading" }
    | { phase: "ready"; request: ClearanceRequestView }
    | { phase: "error"; message: string } =
    activeRequestId === null
      ? { phase: "idle" }
      : detailOutcome === null ||
          detailOutcome.requestId !== activeRequestId ||
          detailOutcome.reloadKey !== detailReloadCount
        ? { phase: "loading" }
        : detailOutcome.result.ok
          ? { phase: "ready", request: detailOutcome.result.request }
          : { phase: "error", message: detailOutcome.result.message };

  useEffect(() => {
    if (!toast || toast.tone === "error") return;
    const timer = window.setTimeout(() => {
      setToast((current) => (current?.id === toast.id ? null : current));
    }, 5500);
    return () => window.clearTimeout(timer);
  }, [toast]);

  useEffect(() => {
    if (!copiedCode) return;
    const timer = window.setTimeout(() => setCopiedCode(null), 2500);
    return () => window.clearTimeout(timer);
  }, [copiedCode]);

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setErrorMessage(null);
    setFilters({ search: search.trim(), status });
  }

  function clearFilters() {
    setSearch("");
    setStatus(initialStatus);
    setLoading(true);
    setErrorMessage(null);
    setFilters({ search: "", status: initialStatus });
  }

  function retryLoad() {
    setLoading(true);
    setErrorMessage(null);
    setReloadCount((count) => count + 1);
  }

  function handleFinalized(item: RegistrarQueueItem, result: FinalizeResult) {
    setEntries((current) => {
      const next = applyFinalizeToQueue(current, filters.status, result);
      if (!next.some((entry) => entry.requestId === selectedId)) {
        setSelectedId(next[0]?.requestId ?? null);
      }
      return next;
    });
    if (filters.status !== "READY_FOR_REGISTRAR") {
      setDetailReloadCount((count) => count + 1);
    }
    setFinalizingItem(null);
    setToast({
      id: Date.now(),
      tone: "success",
      title: `Approved ${item.studentName}`,
      message: `Clearance completed. Verification code: ${result.verificationCode}`,
    });
  }

  async function copyCode(code: string) {
    try {
      await navigator.clipboard.writeText(code);
      setCopiedCode(code);
    } catch {
      setToast({
        id: Date.now(),
        tone: "info",
        title: "Verification code",
        message: code,
      });
    }
  }

  const isCompletedView = initialStatus === "COMPLETED";
  const pageTitle = isCompletedView ? "Completed clearances" : "Ready for registrar";
  const pageDescription = isCompletedView
    ? "Finalized student clearances and their issued certificate verification codes."
    : "Review requests where all four offices approved and issue final registrar approval.";
  const isUnfiltered = filters.status === initialStatus && !filters.search;

  return (
    <div className="flex flex-col gap-4">
      <Card>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
              Registrar
            </p>
            <h1 className="mt-2 text-2xl font-semibold tracking-tight text-ink">
              {pageTitle}
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-relaxed text-muted">
              {pageDescription}
            </p>
          </div>
          {!loading && !errorMessage ? (
            <span className="inline-flex min-h-9 items-center rounded-full border border-line bg-background px-3.5 text-xs font-semibold tabular-nums text-ink">
              {entries.length} {entries.length === 1 ? "request" : "requests"}
            </span>
          ) : null}
        </div>
      </Card>

      <Card>
        <form
          onSubmit={applyFilters}
          className="grid gap-3 sm:grid-cols-[minmax(0,1fr)_13rem_auto_auto] sm:items-end"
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
                if (isRegistrarQueueStatus(selected)) setStatus(selected);
              }}
              className="mt-1.5 min-h-11 w-full rounded-xl border border-line bg-surface px-3 text-sm outline-none focus:border-primary focus:ring-2 focus:ring-primary/20"
            >
              <option value="READY_FOR_REGISTRAR">Ready for approval</option>
              <option value="COMPLETED">Completed</option>
              <option value="ALL">All registrar requests</option>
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

      {loading ? (
        <div className="grid gap-4 lg:grid-cols-[minmax(0,0.95fr)_minmax(0,1.05fr)]">
          <Card className="flex flex-col gap-3">
            <Skeleton className="h-24 w-full" />
            <Skeleton className="h-24 w-full" />
            <Skeleton className="h-24 w-full" />
          </Card>
          <Card className="flex flex-col gap-4">
            <Skeleton className="h-16 w-full" />
            <Skeleton className="h-44 w-full" />
          </Card>
        </div>
      ) : errorMessage ? (
        <EmptyState
          title="Could not load registrar queue"
          detail={errorMessage}
          action={<Button onClick={retryLoad}>Try again</Button>}
        />
      ) : entries.length === 0 ? (
        <EmptyState
          title={
            !isUnfiltered
              ? "No matching requests"
              : isCompletedView
                ? "No completed clearances yet"
                : "Nothing ready yet"
          }
          detail={
            !isUnfiltered
              ? "Try a different student name, university ID, or status filter."
              : isCompletedView
                ? "Finalized clearance requests and their certificate codes will appear here."
                : "Requests that all four offices have approved will show here."
          }
          action={
            !isUnfiltered ? (
              <Button variant="secondary" onClick={clearFilters}>
                Reset filters
              </Button>
            ) : undefined
          }
        />
      ) : (
        <div className="grid items-start gap-4 lg:grid-cols-[minmax(0,0.95fr)_minmax(0,1.05fr)]">
          <Card className="overflow-hidden">
            <div className="-mx-5 -mt-5 mb-4 flex items-center justify-between gap-3 border-b border-line bg-background/70 px-5 py-4 sm:-mx-6 sm:-mt-6 sm:px-6">
              <h2 className="font-semibold text-ink">
                {entries.length} {entries.length === 1 ? "request" : "requests"}
              </h2>
              <span className="text-xs text-muted">First 100 shown</span>
            </div>

            <ul className="flex flex-col gap-3" aria-label="Registrar request queue">
              {entries.map((entry) => {
                const selected = selectedItem?.requestId === entry.requestId;
                const isReady = entry.status === "READY_FOR_REGISTRAR";
                return (
                  <li key={entry.requestId}>
                    <div
                      className={`rounded-2xl border p-4 transition ${
                        selected
                          ? "border-primary bg-primary/[0.04] ring-1 ring-primary/20"
                          : "border-line bg-surface hover:border-primary/40"
                      }`}
                    >
                      <button
                        type="button"
                        onClick={() => setSelectedId(entry.requestId)}
                        aria-pressed={selected}
                        className="w-full text-left focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="min-w-0">
                            <p className="truncate font-semibold text-ink">
                              {entry.studentName}
                            </p>
                            <p className="mt-0.5 text-xs tabular-nums text-muted">
                              {entry.universityId}
                              {entry.departmentName ? ` · ${entry.departmentName}` : ""}
                            </p>
                          </div>
                          <StatusBadge status={isReady ? "pending" : "approved"} />
                        </div>

                        <div className="mt-3 flex flex-wrap items-center justify-between gap-2 text-xs text-muted">
                          <span>
                            {requestTypeLabel(entry.requestType)} · {entry.academicYear}
                          </span>
                          <span className="font-medium text-ink">
                            {isReady
                              ? `All ${entry.approvedSteps} offices approved`
                              : entry.verificationCode ?? "Completed"}
                          </span>
                        </div>
                      </button>

                      {isReady ? (
                        <div className="mt-3 border-t border-line pt-3 lg:hidden">
                          <button
                            type="button"
                            onClick={() => setFinalizingItem(entry)}
                            className="inline-flex min-h-11 w-full items-center justify-center rounded-full bg-approved px-5 text-sm font-medium text-white transition hover:bg-approved/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-approved"
                          >
                            Give final approval
                          </button>
                        </div>
                      ) : null}
                    </div>
                  </li>
                );
              })}
            </ul>
          </Card>

          {selectedItem ? (
            <Card className="lg:sticky lg:top-6">
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-line pb-4">
                <div className="min-w-0">
                  <p className="text-xs font-medium tracking-[0.18em] text-primary uppercase">
                    Selected request
                  </p>
                  <h2 className="mt-1.5 text-xl font-semibold tracking-tight text-ink">
                    {selectedItem.studentName}
                  </h2>
                  <p className="mt-1 text-sm tabular-nums text-muted">
                    {selectedItem.universityId}
                    {selectedItem.departmentName ? ` · ${selectedItem.departmentName}` : ""}
                  </p>
                </div>
                <StatusBadge
                  status={
                    selectedItem.status === "READY_FOR_REGISTRAR" ? "pending" : "approved"
                  }
                />
              </div>

              <dl className="mt-4 grid grid-cols-1 gap-3 border-b border-line pb-4 text-sm sm:grid-cols-2">
                <div>
                  <dt className="text-xs text-muted">Clearance type</dt>
                  <dd className="mt-0.5 font-medium text-ink">
                    {requestTypeLabel(selectedItem.requestType)} · {selectedItem.academicYear}
                  </dd>
                </div>
                <div>
                  <dt className="text-xs text-muted">Office progress</dt>
                  <dd className="mt-0.5 font-medium text-approved">
                    {selectedItem.approvedSteps} of {selectedItem.totalSteps} offices approved
                  </dd>
                </div>
                <div>
                  <dt className="text-xs text-muted">Submitted</dt>
                  <dd className="mt-0.5 text-ink">
                    {formatBothCalendars(selectedItem.submittedAt) ?? "—"}
                  </dd>
                </div>
                {selectedItem.completedAt ? (
                  <div>
                    <dt className="text-xs text-muted">Completed</dt>
                    <dd className="mt-0.5 text-ink">
                      {formatCertificateDate(selectedItem.completedAt) ?? "—"}
                    </dd>
                  </div>
                ) : null}
              </dl>

              {selectedItem.status === "COMPLETED" && selectedItem.verificationCode ? (
                <div className="mt-4 rounded-2xl border border-approved/25 bg-approved/5 p-4">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <p className="text-xs font-semibold tracking-wide text-approved uppercase">
                        Certificate issued
                      </p>
                      <p className="mt-1 font-mono text-base font-semibold tracking-wide text-ink">
                        {selectedItem.verificationCode}
                      </p>
                    </div>
                    <Button
                      variant="secondary"
                      onClick={() => void copyCode(selectedItem.verificationCode!)}
                      className="text-xs"
                    >
                      {copiedCode === selectedItem.verificationCode ? "Copied" : "Copy code"}
                    </Button>
                  </div>
                  {selectedItem.issuedAt ? (
                    <p className="mt-2 text-xs text-muted">
                      Issued {formatCertificateDate(selectedItem.issuedAt)}
                    </p>
                  ) : null}
                </div>
              ) : null}

              <div className="mt-5">
                <h3 className="mb-3 text-sm font-semibold text-ink">Office approvals</h3>
                {detailPhase.phase === "loading" ? (
                  <div className="flex flex-col gap-3">
                    <Skeleton className="h-14 w-full" />
                    <Skeleton className="h-14 w-full" />
                    <Skeleton className="h-14 w-full" />
                  </div>
                ) : detailPhase.phase === "error" ? (
                  <div className="rounded-2xl border border-line bg-background/60 p-4 text-sm">
                    <p className="text-muted">{detailPhase.message}</p>
                    <Button
                      variant="secondary"
                      onClick={() => setDetailReloadCount((count) => count + 1)}
                      className="mt-3"
                    >
                      Reload details
                    </Button>
                  </div>
                ) : detailPhase.phase === "ready" ? (
                  <RequestSteps request={detailPhase.request} />
                ) : null}
              </div>

              {selectedItem.status === "READY_FOR_REGISTRAR" ? (
                <div className="mt-6 border-t border-line pt-4">
                  <button
                    type="button"
                    onClick={() => setFinalizingItem(selectedItem)}
                    className="inline-flex min-h-11 w-full items-center justify-center rounded-full bg-approved px-5 text-sm font-medium text-white transition hover:bg-approved/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-approved"
                  >
                    Give final approval
                  </button>
                </div>
              ) : null}
            </Card>
          ) : null}
        </div>
      )}

      <FinalizeDialog
        key={finalizingItem ? `finalize-${finalizingItem.requestId}` : "closed"}
        item={finalizingItem}
        onClose={() => setFinalizingItem(null)}
        onFinalized={handleFinalized}
      />

      {toast ? (
        <div className="fixed inset-x-4 bottom-4 z-40 sm:left-auto sm:right-6 sm:w-[25rem]">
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
