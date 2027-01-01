"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { useLanguage } from "@/components/i18n/language-provider";
import { CertificateDownload } from "@/components/student/certificate-download";
import { RequestSteps } from "@/components/student/request-steps";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { LoadError } from "@/components/ui/load-error";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge } from "@/components/ui/status-badge";
import { canDownloadCertificate } from "@/lib/certificate";
import { officeLabel } from "@/lib/i18n";
import {
  findCurrentRequest,
  formatRequestStatus,
  loadMyRequests,
  readClearanceRequest,
  readLastRequestJson,
  requestBadgeStatus,
  requestHref,
  requestTypeLabel,
  saveLastRequest,
  type ClearanceRequestView,
} from "@/lib/request";

const OFFICES = [
  { type: "LIBRARY", name: "Library" },
  { type: "DORMITORY", name: "Dormitory" },
  { type: "CAFETERIA", name: "Cafeteria" },
  { type: "DEPARTMENT", name: "Department" },
];

export function StudentHome() {
  const { user } = useAuth();
  const { locale } = useLanguage();
  const firstName = user?.name?.trim().split(/\s+/)[0] || "there";
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [currentRequest, setCurrentRequest] = useState<ClearanceRequestView | null>(null);
  const [reloadToken, setReloadToken] = useState(0);

  useEffect(() => {
    if (!user) return;
    let cancelled = false;
    const userId = user.id;

    async function load() {
      const cached = readCachedRequest(userId);
      if (cached && !cancelled) {
        setCurrentRequest(cached);
      }

      const mine = await loadMyRequests();
      if (cancelled) return;

      if (mine.ok) {
        const next = findCurrentRequest(mine.requests);
        setCurrentRequest(next);
        setErrorMessage(null);
        if (next) saveLastRequest(userId, next);
      } else {
        setCurrentRequest(null);
        setErrorMessage(mine.message);
      }
      setLoading(false);
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, [user, reloadToken]);

  function retryLoad() {
    setLoading(true);
    setErrorMessage(null);
    setReloadToken(Date.now());
  }

  return (
    <div className="flex flex-col gap-4">
      <Card className="overflow-hidden">
        <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Student</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">
            Hi, {firstName}
          </h1>
          <p className="mt-1.5 max-w-xl text-sm leading-relaxed text-muted">
            Start one clearance request for this academic year. Every campus office except
            Registrar gets a pending step. Registrar opens only after those offices approve.
          </p>
        </div>

        <ol className="grid gap-2 sm:grid-cols-2">
          {OFFICES.map((office, index) => (
            <li
              key={office.type}
              className="flex min-h-11 items-center gap-3 rounded-xl border border-line bg-background px-3"
            >
              <span className="grid h-7 w-7 place-items-center rounded-full bg-primary/10 text-xs font-semibold text-primary">
                {index + 1}
              </span>
              <span className="text-sm font-medium text-ink">
                {officeLabel(locale, office.type, office.name)}
              </span>
            </li>
          ))}
        </ol>

        <div className="mt-5">
          <Link
            href="/student/new"
            className="inline-flex min-h-11 min-w-11 w-full items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90 sm:w-auto"
          >
            New request
          </Link>
        </div>
      </Card>

      {loading && !currentRequest ? (
        <Card className="flex flex-col gap-3" aria-busy="true" aria-live="polite">
          <p className="sr-only">Loading your request</p>
          <Skeleton className="h-4 w-28" />
          <Skeleton className="h-7 w-48" />
          <Skeleton className="h-11 w-full" />
          <Skeleton className="h-11 w-full" />
        </Card>
      ) : errorMessage ? (
        <LoadError
          title="Could not load your request"
          detail={errorMessage}
          onRetry={retryLoad}
        />
      ) : currentRequest ? (
        <CurrentRequest request={currentRequest} />
      ) : (
        <EmptyState
          title="No request yet"
          detail="Start a clearance request for this academic year. Each office step will show here as Pending."
          action={
            <Link
              href="/student/new"
              className="inline-flex min-h-11 items-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
            >
              Start a request
            </Link>
          }
        />
      )}
    </div>
  );
}

function readCachedRequest(userId: number): ClearanceRequestView | null {
  const raw = readLastRequestJson(userId);
  if (!raw) return null;
  try {
    return readClearanceRequest(JSON.parse(raw) as unknown);
  } catch {
    return null;
  }
}

function CurrentRequest({ request }: { request: ClearanceRequestView }) {
  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
            Current request
          </p>
          <h2 className="mt-2 text-xl font-semibold tracking-tight">
            {requestTypeLabel(request.type)} · {request.academicYear}
          </h2>
          <p className="mt-1.5 text-sm leading-relaxed text-muted">
            {formatRequestStatus(request.status)}. Open the tracker to see comments and dates.
          </p>
        </div>
        <StatusBadge status={requestBadgeStatus(request.status)} />
      </div>
      <div className="mt-4">
        <RequestSteps request={request} />
      </div>
      {canDownloadCertificate(request.status, request.verificationCode) ? (
        <div className="mt-5">
          <CertificateDownload
            requestId={request.id}
            status={request.status}
            verificationCode={request.verificationCode}
          />
        </div>
      ) : null}
      <div className="mt-5">
        <Link
          href={requestHref(request.id)}
          className="inline-flex min-h-11 items-center rounded-full px-5 text-sm font-medium text-primary hover:underline"
        >
          Open this request
        </Link>
      </div>
    </Card>
  );
}
