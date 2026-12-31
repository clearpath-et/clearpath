"use client";

import { useState } from "react";
import { useLanguage } from "@/components/layout/language-provider";
import { Button } from "@/components/ui/button";
import { formatBothCalendars } from "@/lib/ethiopianDate";
import { translateOfficeName, translateStatus } from "@/lib/i18n";
import {
  stepBadgeStatus,
  stepCommentText,
  type ClearanceRequestView,
} from "@/lib/request";
import {
  canRequestRecheck,
  requestStepRecheck,
  type RecheckedStep,
} from "@/lib/step-recheck";

const NODE: Record<"pending" | "approved" | "rejected", string> = {
  pending: "border-pending bg-pending/15 text-pending",
  approved: "border-approved bg-approved text-white",
  rejected: "border-rejected bg-rejected text-white",
};

const RAIL: Record<"pending" | "approved" | "rejected", string> = {
  pending: "bg-line",
  approved: "bg-approved/40",
  rejected: "bg-rejected/40",
};

const LABEL: Record<"pending" | "approved" | "rejected", string> = {
  pending: "text-pending",
  approved: "text-approved",
  rejected: "text-rejected",
};

export function RequestSteps({
  request,
  onRechecked,
}: {
  request: ClearanceRequestView;
  onRechecked?: (officeName: string, recheck: RecheckedStep) => void;
}) {
  const { language } = useLanguage();
  const [pendingStepId, setPendingStepId] = useState<number | null>(null);
  const [stepErrors, setStepErrors] = useState<Record<number, string>>({});

  async function handleRecheck(stepId: number, officeName: string) {
    if (pendingStepId !== null) return;
    setPendingStepId(stepId);
    setStepErrors((current) => {
      const next = { ...current };
      delete next[stepId];
      return next;
    });

    const result = await requestStepRecheck(stepId);
    setPendingStepId(null);

    if (!result.ok) {
      setStepErrors((current) => ({ ...current, [stepId]: result.message }));
      return;
    }

    onRechecked?.(officeName, result.recheck);
  }

  if (request.steps.length === 0) {
    return (
      <p className="text-sm leading-relaxed text-muted">
        This request has no office steps yet.
      </p>
    );
  }

  return (
    <ol aria-label="Office progress" className="flex flex-col">
      {request.steps.map((step, index) => {
        const tone = stepBadgeStatus(step.status);
        const last = index === request.steps.length - 1;
        const comment = stepCommentText(step);
        const decided = formatBothCalendars(step.decidedAt);
        const submitted = formatBothCalendars(request.submittedAt);
        const date = decided ?? (submitted ? `Submitted ${submitted}` : "Not decided yet");
        const showRecheck =
          Boolean(onRechecked) && canRequestRecheck(request.status, step.status);
        const isSending = pendingStepId === step.id;
        const stepError = stepErrors[step.id];

        return (
          <li key={step.id} className="grid grid-cols-[1.75rem_minmax(0,1fr)] gap-x-3">
            <div className="flex flex-col items-center">
              <span
                aria-hidden
                className={`grid h-7 w-7 shrink-0 place-items-center rounded-full border-2 text-[11px] font-semibold ${NODE[tone]}`}
              >
                {tone === "approved" ? "✓" : tone === "rejected" ? "!" : index + 1}
              </span>
              {last ? null : (
                <span aria-hidden className={`mt-1 w-0.5 flex-1 min-h-6 ${RAIL[tone]}`} />
              )}
            </div>

            <div className={`min-w-0 ${last ? "pb-0" : "pb-5"}`}>
              <div className="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1">
                <p className="text-base font-semibold tracking-tight text-ink">
                  {translateOfficeName(step.officeName, language)}
                </p>
                <p className={`text-sm font-medium ${LABEL[tone]}`}>
                  {translateStatus(step.status, language)}
                </p>
              </div>

              {tone === "rejected" ? (
                <div className="mt-2.5 rounded-2xl border border-rejected/25 bg-rejected/5 px-4 py-3.5">
                  <p className="text-xs font-semibold tracking-wide text-rejected uppercase">
                    Why it was rejected
                  </p>
                  <p className="mt-1 text-sm font-medium leading-relaxed text-ink">{comment}</p>
                  {showRecheck ? (
                    <div className="mt-3 flex flex-col gap-2.5 border-t border-rejected/15 pt-3 sm:flex-row sm:items-center sm:justify-between">
                      <p className="text-xs leading-relaxed text-muted">
                        Resolved this issue? Send only {step.officeName} back for review.
                      </p>
                      <Button
                        variant="secondary"
                        disabled={pendingStepId !== null}
                        onClick={() => void handleRecheck(step.id, step.officeName)}
                        aria-label={`Request re-check for ${step.officeName}`}
                        className="w-full shrink-0 border-rejected/30 text-rejected hover:bg-rejected hover:text-white focus-visible:outline-rejected sm:w-auto"
                      >
                        {isSending ? "Sending..." : "Request re-check"}
                      </Button>
                    </div>
                  ) : null}
                  {stepError ? (
                    <p role="alert" className="mt-2 text-xs font-medium text-rejected">
                      {stepError}
                    </p>
                  ) : null}
                </div>
              ) : (
                <p className="mt-1 text-sm leading-relaxed text-muted">{comment}</p>
              )}

              <p className="mt-1.5 text-sm text-muted">{date}</p>
              {step.reviewerName ? (
                <p className="mt-0.5 text-sm text-muted">Reviewed by {step.reviewerName}</p>
              ) : null}
            </div>
          </li>
        );
      })}
    </ol>
  );
}
