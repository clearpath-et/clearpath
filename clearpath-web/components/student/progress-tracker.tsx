"use client";

import Link from "next/link";
import { useState } from "react";
import { useLanguage } from "@/components/layout/language-provider";
import { CertificateDownload } from "@/components/student/certificate-download";
import { RequestSteps } from "@/components/student/request-steps";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { StatusBadge } from "@/components/ui/status-badge";
import { formatBothCalendars } from "@/lib/ethiopianDate";
import { translateStatus } from "@/lib/i18n";
import {
  canCancelRequest,
  cancelClearanceRequest,
  requestBadgeStatus,
  requestHref,
  requestTypeLabel,
  trackerHeadline,
  type ClearanceRequestView,
} from "@/lib/request";
import type { RecheckedStep } from "@/lib/step-recheck";

export function ProgressTracker({
  request,
  otherRequests = [],
  onRechecked,
  onCancelled,
}: {
  request: ClearanceRequestView;
  otherRequests?: ClearanceRequestView[];
  onRechecked?: (officeName: string, recheck: RecheckedStep) => void;
  onCancelled?: (updated: ClearanceRequestView) => void;
}) {
  const { language } = useLanguage();
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [cancelError, setCancelError] = useState<string | null>(null);

  const submitted = formatBothCalendars(request.submittedAt);
  const others = otherRequests.filter((item) => item.id !== request.id);
  const showCancel = Boolean(onCancelled) && canCancelRequest(request);

  async function confirmCancel() {
    if (cancelling) return;
    setCancelling(true);
    setCancelError(null);
    const result = await cancelClearanceRequest(request.id);
    setCancelling(false);
    if (!result.ok) {
      setCancelError(result.message);
      return;
    }
    setConfirmOpen(false);
    onCancelled?.(result.request);
  }

  return (
    <div className="flex flex-col gap-5">
      <header className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-ink sm:text-[1.75rem]">
            {requestTypeLabel(request.type)} clearance
          </h1>
          <p className="mt-1 text-sm text-muted">Academic year {request.academicYear}</p>
          {submitted ? <p className="mt-1 text-sm text-muted">Submitted {submitted}</p> : null}
          <p className="mt-3 max-w-prose text-base leading-relaxed text-ink">
            {trackerHeadline(request)}
          </p>
          <p className="mt-1 text-sm text-muted">{translateStatus(request.status, language)}</p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <StatusBadge status={requestBadgeStatus(request.status)} />
          {showCancel ? (
            <Button
              variant="danger"
              className="px-4 text-xs sm:text-sm"
              onClick={() => {
                setCancelError(null);
                setConfirmOpen(true);
              }}
            >
              Cancel request
            </Button>
          ) : null}
        </div>
      </header>

      <RequestSteps request={request} onRechecked={onRechecked} />

      <CertificateDownload
        requestId={request.id}
        status={request.status}
        verificationCode={request.verificationCode}
      />

      {others.length > 0 ? (
        <div className="border-t border-line pt-4">
          <p className="text-sm font-medium text-ink">Other requests</p>
          <ul className="mt-2 flex flex-col gap-1">
            {others.map((item) => (
              <li key={item.id}>
                <Link
                  href={requestHref(item.id)}
                  className="inline-flex min-h-11 items-center text-sm font-medium text-primary hover:underline"
                >
                  {requestTypeLabel(item.type)} {item.academicYear}
                </Link>
              </li>
            ))}
          </ul>
        </div>
      ) : null}

      <Modal
        open={confirmOpen}
        title="Cancel this request?"
        description="No office has decided yet. Cancelling marks this request as cancelled."
        disableClose={cancelling}
        onClose={() => {
          if (!cancelling) setConfirmOpen(false);
        }}
      >
        <div className="flex flex-col gap-3">
          {cancelError ? (
            <p role="alert" className="text-sm text-rejected">
              {cancelError}
            </p>
          ) : null}
          <div className="flex flex-wrap gap-3">
            <Button variant="danger" disabled={cancelling} onClick={() => void confirmCancel()}>
              {cancelling ? "Cancelling..." : "Confirm cancel"}
            </Button>
            <Button
              variant="secondary"
              disabled={cancelling}
              onClick={() => setConfirmOpen(false)}
            >
              Keep request
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
