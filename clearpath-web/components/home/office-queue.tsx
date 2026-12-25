"use client";

import { useEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge, type RequestStatus } from "@/components/ui/status-badge";
import { formatSubmittedAt, requestTypeLabel } from "@/lib/request";
import {
  loadOfficeQueue,
  type OfficeQueueEntry,
  type QueueStatus,
} from "@/lib/office-queue";

export function OfficeQueue() {
  const { user } = useAuth();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<QueueStatus>("PENDING");
  const [filters, setFilters] = useState({ search: "", status: "PENDING" as QueueStatus });
  const [entries, setEntries] = useState<OfficeQueueEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;

    loadOfficeQueue(filters.search, filters.status).then((result) => {
      if (cancelled) return;
      if (result.ok) {
        setEntries(result.entries);
      } else {
        setErrorMessage(result.message);
      }
      setLoading(false);
    });

    return () => {
      cancelled = true;
    };
  }, [filters]);

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setErrorMessage(null);
    setFilters({ search: search.trim(), status });
  }

  function clearFilters() {
    setSearch("");
    setStatus("PENDING");
    setLoading(true);
    setErrorMessage(null);
    setFilters({ search: "", status: "PENDING" });
  }

  const title = user?.role === "DEPARTMENT_HEAD"
    ? "Department queue"
    : `${user?.office?.name ?? "Office"} queue`;
  const isClearQueue = filters.status === "PENDING" && !filters.search;

  return (
    <div className="flex flex-col gap-4">
      <Card>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
          {user?.role === "DEPARTMENT_HEAD" ? "Department head" : "Office"}
        </p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight">{title}</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          Search students by name or university ID, then filter the clearance steps by status.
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
            {loading ? "Loading queue..." : `${entries.length} ${entries.length === 1 ? "step" : "steps"}`}
          </h2>
          <span className="text-xs text-muted">Showing the first 100 results</span>
        </div>

        {loading ? (
          <div className="flex flex-col gap-3">
            <Skeleton className="h-16 w-full" />
            <Skeleton className="h-16 w-full" />
          </div>
        ) : errorMessage ? (
          <EmptyState title="Could not load queue" detail={errorMessage} />
        ) : entries.length === 0 ? (
          <EmptyState
            title={isClearQueue ? "Queue is clear" : "No matching steps"}
            detail={
              isClearQueue
                ? "There are no students waiting for your office right now."
                : "Try a different student name, university ID, or status."
            }
          />
        ) : (
          <>
            <ul className="flex flex-col gap-3 md:hidden">
              {entries.map((entry) => (
                <li key={entry.stepId}>
                  <QueueCard entry={entry} />
                </li>
              ))}
            </ul>
            <div className="hidden overflow-x-auto md:block">
              <table className="w-full min-w-[760px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-line text-xs uppercase tracking-wide text-muted">
                    <th className="pb-3 pr-4 font-medium">Student</th>
                    <th className="pb-3 pr-4 font-medium">Department</th>
                    <th className="pb-3 pr-4 font-medium">Request</th>
                    <th className="pb-3 pr-4 font-medium">Office</th>
                    <th className="pb-3 pr-4 font-medium">Status</th>
                    <th className="pb-3 font-medium">Submitted</th>
                  </tr>
                </thead>
                <tbody>
                  {entries.map((entry) => (
                    <tr key={entry.stepId} className="border-b border-line last:border-0">
                      <td className="py-4 pr-4">
                        <p className="font-medium text-ink">{entry.studentName}</p>
                        <p className="mt-1 text-xs text-muted">{entry.universityId}</p>
                      </td>
                      <td className="py-4 pr-4 text-ink">{entry.departmentName ?? "—"}</td>
                      <td className="py-4 pr-4 text-ink">
                        {requestTypeLabel(entry.requestType)} · {entry.academicYear}
                      </td>
                      <td className="py-4 pr-4 text-ink">{entry.officeName}</td>
                      <td className="py-4 pr-4">
                        <QueueStatusBadge status={entry.status} />
                      </td>
                      <td className="py-4 text-muted">{formatSubmittedAt(entry.submittedAt) ?? "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </Card>
    </div>
  );
}

function QueueCard({ entry }: { entry: OfficeQueueEntry }) {
  return (
    <article className="rounded-2xl border border-line px-4 py-4">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="font-medium text-ink">{entry.studentName}</p>
          <p className="mt-1 break-all text-sm text-muted">{entry.universityId}</p>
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
          <dd className="mt-0.5 font-medium text-ink">{entry.officeName}</dd>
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
    </article>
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
