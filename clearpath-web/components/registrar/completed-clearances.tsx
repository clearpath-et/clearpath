"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { formatCertificateDate } from "@/lib/ethiopianDate";
import { loadRegistrarRequests, type RegistrarQueueItem } from "@/lib/registrar";
import { requestTypeLabel } from "@/lib/request";

export function CompletedClearances() {
  const [entries, setEntries] = useState<RegistrarQueueItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [reloadCount, setReloadCount] = useState(0);

  useEffect(() => {
    let cancelled = false;

    loadRegistrarRequests("", "COMPLETED").then((result) => {
      if (cancelled) return;
      if (result.ok) {
        setEntries(result.entries.filter((entry) => entry.status === "COMPLETED"));
        setErrorMessage(null);
      } else {
        setEntries([]);
        setErrorMessage(result.message);
      }
      setLoading(false);
    });

    return () => {
      cancelled = true;
    };
  }, [reloadCount]);

  function retryLoad() {
    setLoading(true);
    setErrorMessage(null);
    setReloadCount((count) => count + 1);
  }

  return (
    <div className="mx-auto flex w-full max-w-xl flex-col gap-5">
      <header>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Completed clearances</h1>
        <p className="mt-2 max-w-prose text-sm leading-relaxed text-muted">
          Finished requests and the verification code issued with each certificate.
        </p>
      </header>

      {loading ? (
        <div className="flex flex-col" aria-busy="true" aria-label="Loading completed clearances">
          <Skeleton className="h-24 w-full rounded-none" />
          <Skeleton className="mt-px h-24 w-full rounded-none" />
        </div>
      ) : errorMessage ? (
        <EmptyState
          title="Could not load completed clearances"
          detail={errorMessage}
          action={<Button onClick={retryLoad}>Try again</Button>}
        />
      ) : entries.length === 0 ? (
        <EmptyState
          title="No completed clearances yet"
          detail="A request moves here after the registrar finalizes it."
        />
      ) : (
        <ul className="divide-y divide-line border-y border-line bg-surface" aria-label="Completed clearances">
          {entries.map((entry) => (
            <li key={entry.requestId} className="px-4 py-4 sm:px-5">
              <p className="font-medium text-ink">{entry.studentName}</p>
              <p className="mt-0.5 text-sm tabular-nums text-muted">{entry.universityId}</p>
              <p className="mt-2 text-sm text-ink">
                {requestTypeLabel(entry.requestType)}
                <span className="text-muted"> · {entry.academicYear}</span>
              </p>
              {entry.verificationCode ? (
                <p className="mt-2 font-mono text-sm text-ink">{entry.verificationCode}</p>
              ) : null}
              {entry.completedAt ? (
                <p className="mt-1 text-sm text-muted">
                  {formatCertificateDate(entry.completedAt) ?? entry.completedAt}
                </p>
              ) : null}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
