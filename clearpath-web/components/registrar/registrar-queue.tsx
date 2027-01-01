"use client";

import { useEffect, useRef, useState } from "react";
import { EmptyState } from "@/components/ui/empty-state";
import { LoadError } from "@/components/ui/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { Toast } from "@/components/ui/toast";
import {
  finalizeClearanceRequest,
  loadReadyRegistrarQueue,
  removeReadyRequest,
  type RegistrarQueueItem,
} from "@/lib/registrar";
import { requestTypeLabel } from "@/lib/request";

type QueueToast = {
  id: number;
  tone: "success" | "error";
  title: string;
  message: string;
};

export function RegistrarQueue() {
  const [entries, setEntries] = useState<RegistrarQueueItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [reloadCount, setReloadCount] = useState(0);
  const [finalizingId, setFinalizingId] = useState<number | null>(null);
  const [toast, setToast] = useState<QueueToast | null>(null);
  const toastId = useRef(0);

  useEffect(() => {
    let cancelled = false;

    loadReadyRegistrarQueue().then((result) => {
      if (cancelled) return;
      if (result.ok) {
        setEntries(result.entries);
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

  useEffect(() => {
    if (!toast || toast.tone === "error") return;
    const timer = window.setTimeout(() => {
      setToast((current) => (current?.id === toast.id ? null : current));
    }, 5000);
    return () => window.clearTimeout(timer);
  }, [toast]);

  function retryLoad() {
    setLoading(true);
    setErrorMessage(null);
    setReloadCount((count) => count + 1);
  }

  async function finalizeRow(item: RegistrarQueueItem) {
    if (finalizingId !== null) return;

    setFinalizingId(item.requestId);
    const outcome = await finalizeClearanceRequest(item.requestId, "");
    setFinalizingId(null);

    if (!outcome.ok) {
      toastId.current += 1;
      setToast({
        id: toastId.current,
        tone: "error",
        title: "Could not finalize",
        message: outcome.message,
      });
      return;
    }

    setEntries((current) => removeReadyRequest(current, item.requestId));
    toastId.current += 1;
    setToast({
      id: toastId.current,
      tone: "success",
      title: `Finalized ${item.studentName}`,
      message: "The request left this list.",
    });
  }

  return (
    <div className="mx-auto flex w-full max-w-xl flex-col gap-5">
      <header>
        <h1 className="text-2xl font-semibold tracking-tight text-ink">Ready for registrar</h1>
        <p className="mt-2 max-w-prose text-sm leading-relaxed text-muted">
          These students already have every office approval. Finalize a request to finish it.
        </p>
      </header>

      {loading ? (
        <div className="flex flex-col" aria-busy="true" aria-label="Loading ready requests">
          <Skeleton className="h-28 w-full rounded-none" />
          <Skeleton className="mt-px h-28 w-full rounded-none" />
          <Skeleton className="mt-px h-28 w-full rounded-none" />
        </div>
      ) : errorMessage ? (
        <LoadError
          title="Could not load the ready list"
          detail={errorMessage}
          onRetry={retryLoad}
        />
      ) : entries.length === 0 ? (
        <EmptyState
          title="No students are waiting."
          detail="A student appears here after Library, Dormitory, Cafeteria, and Department approve. Check back after those offices finish."
        />
      ) : (
        <ul className="divide-y divide-line border-y border-line bg-surface" aria-label="Ready for registrar">
          {entries.map((entry) => {
            const busy = finalizingId === entry.requestId;
            return (
              <li key={entry.requestId} className="px-4 py-4 sm:px-5">
                <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                  <div className="min-w-0">
                    <p className="font-medium text-ink">{entry.studentName}</p>
                    <p className="mt-0.5 text-sm tabular-nums text-muted">{entry.universityId}</p>
                    <p className="mt-2 text-sm text-ink">{requestTypeLabel(entry.requestType)}</p>
                    <p className="text-sm tabular-nums text-muted">{entry.academicYear}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => void finalizeRow(entry)}
                    disabled={finalizingId !== null}
                    aria-label={`Finalize ${entry.studentName}`}
                    className="inline-flex min-h-11 w-full items-center justify-center rounded-full bg-approved px-5 text-sm font-medium text-white transition hover:bg-approved/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-approved disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
                  >
                    {busy ? "Finalizing..." : "Finalize"}
                  </button>
                </div>
              </li>
            );
          })}
        </ul>
      )}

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
