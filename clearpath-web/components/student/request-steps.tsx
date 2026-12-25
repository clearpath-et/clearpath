import { formatBothCalendars } from "@/lib/ethiopianDate";
import {
  stepBadgeStatus,
  stepCommentText,
  stepStatusLabel,
  type ClearanceRequestView,
} from "@/lib/request";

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

export function RequestSteps({ request }: { request: ClearanceRequestView }) {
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
                <p className="text-base font-semibold tracking-tight text-ink">{step.officeName}</p>
                <p className={`text-sm font-medium ${LABEL[tone]}`}>{stepStatusLabel(step.status)}</p>
              </div>
              <p
                className={`mt-1 text-sm leading-relaxed ${
                  tone === "rejected" ? "text-rejected" : "text-muted"
                }`}
              >
                {comment}
              </p>
              <p className="mt-1 text-sm text-muted">{date}</p>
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
