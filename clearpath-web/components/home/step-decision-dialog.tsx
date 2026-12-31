"use client";

import { useEffect, useId, useRef, useState, type FormEvent } from "react";
import { useLanguage } from "@/components/i18n/language-provider";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { StatusBadge } from "@/components/ui/status-badge";
import { officeLabel } from "@/lib/i18n";
import type { OfficeQueueEntry } from "@/lib/office-queue";
import { requestTypeLabel } from "@/lib/request";
import {
  MAX_DECISION_NOTE_LENGTH,
  QUICK_REJECT_REASONS,
  canSubmitDecision,
  submitStepDecision,
  validateDecisionNote,
  type StepDecisionMode,
  type StepDecisionPayload,
} from "@/lib/step-decision";

export function StepDecisionDialog({
  entry,
  initialMode,
  onClose,
  onDecided,
}: {
  entry: OfficeQueueEntry | null;
  initialMode: StepDecisionMode;
  onClose: () => void;
  onDecided: (entry: OfficeQueueEntry, mode: StepDecisionMode, decision: StepDecisionPayload) => void;
}) {
  const { locale } = useLanguage();
  const [mode, setMode] = useState<StepDecisionMode>(initialMode);
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const noteId = useId();
  const helperId = useId();
  const errorId = useId();

  useEffect(() => {
    if (!entry || mode !== "reject") return;
    const timer = window.setTimeout(() => {
      textareaRef.current?.focus();
    }, 30);
    return () => window.clearTimeout(timer);
  }, [entry, mode]);

  const isReject = mode === "reject";
  const trimmedLength = note.trim().length;
  const isOverLimit = trimmedLength > MAX_DECISION_NOTE_LENGTH;
  const submitEnabled = canSubmitDecision(mode, note, submitting);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!entry || submitting) return;

    const validation = validateDecisionNote(mode, note);
    if (!validation.ok) {
      setErrorMessage(validation.message);
      textareaRef.current?.focus();
      return;
    }

    setSubmitting(true);
    setErrorMessage(null);
    const result = await submitStepDecision(entry.stepId, mode, note);
    setSubmitting(false);

    if (!result.ok) {
      setErrorMessage(result.message);
      return;
    }

    onDecided(entry, mode, result.decision);
  }

  function handleModeChange(next: StepDecisionMode) {
    if (submitting || next === mode) return;
    setMode(next);
    setErrorMessage(null);
  }

  function applyQuickReason(reason: string) {
    if (submitting) return;
    setNote(reason);
    setErrorMessage(null);
    textareaRef.current?.focus();
  }

  return (
    <Modal
      open={entry !== null}
      title={isReject ? "Reject clearance step" : "Approve clearance step"}
      description={
        entry
          ? `${officeLabel(locale, entry.officeType, entry.officeName)} review — decide without leaving your queue.`
          : undefined
      }
      disableClose={submitting}
      onClose={onClose}
    >
      {entry ? (
        <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-5">
          <div className="rounded-2xl border border-line bg-background/70 px-4 py-3.5">
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0">
                <p className="truncate font-semibold text-ink">{entry.studentName}</p>
                <p className="mt-0.5 text-xs tabular-nums text-muted">
                  {entry.universityId}
                  {entry.departmentName ? ` · ${entry.departmentName}` : ""}
                </p>
              </div>
              <StatusBadge status="pending" />
            </div>
            <p className="mt-2.5 border-t border-line pt-2.5 text-xs text-muted">
              {requestTypeLabel(entry.requestType)} · Academic year {entry.academicYear}
            </p>
          </div>

          <div
            role="radiogroup"
            aria-label="Decision"
            className="grid grid-cols-2 gap-1.5 rounded-2xl border border-line bg-background p-1"
          >
            <button
              type="button"
              role="radio"
              aria-checked={!isReject}
              disabled={submitting}
              onClick={() => handleModeChange("approve")}
              className={`min-h-11 rounded-xl px-3 text-sm font-medium transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-approved disabled:cursor-not-allowed disabled:opacity-60 ${
                !isReject
                  ? "bg-surface text-approved shadow-sm ring-1 ring-approved/25"
                  : "text-muted hover:text-ink"
              }`}
            >
              Approve
            </button>
            <button
              type="button"
              role="radio"
              aria-checked={isReject}
              disabled={submitting}
              onClick={() => handleModeChange("reject")}
              className={`min-h-11 rounded-xl px-3 text-sm font-medium transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-rejected disabled:cursor-not-allowed disabled:opacity-60 ${
                isReject
                  ? "bg-surface text-rejected shadow-sm ring-1 ring-rejected/25"
                  : "text-muted hover:text-ink"
              }`}
            >
              Reject
            </button>
          </div>

          <div className="flex flex-col gap-2">
            <div className="flex items-baseline justify-between gap-2">
              <label htmlFor={noteId} className="text-sm font-medium text-ink">
                {isReject ? "Reason for rejection" : "Note for the student"}{" "}
                <span className={isReject ? "text-rejected" : "font-normal text-muted"}>
                  {isReject ? "(required)" : "(optional)"}
                </span>
              </label>
              <span
                className={`text-xs tabular-nums ${
                  isOverLimit ? "font-medium text-rejected" : "text-muted"
                }`}
              >
                {trimmedLength} / {MAX_DECISION_NOTE_LENGTH}
              </span>
            </div>

            {isReject ? (
              <div className="flex flex-wrap gap-1.5" aria-label="Quick rejection reasons">
                {QUICK_REJECT_REASONS.map((reason) => {
                  const active = note.trim() === reason;
                  return (
                    <button
                      key={reason}
                      type="button"
                      disabled={submitting}
                      onClick={() => applyQuickReason(reason)}
                      className={`min-h-8 rounded-full border px-3 text-xs font-medium transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-rejected disabled:cursor-not-allowed disabled:opacity-60 ${
                        active
                          ? "border-rejected/40 bg-rejected/10 text-rejected"
                          : "border-line bg-surface text-muted hover:border-rejected/30 hover:text-ink"
                      }`}
                    >
                      {reason}
                    </button>
                  );
                })}
              </div>
            ) : null}

            <textarea
              ref={textareaRef}
              id={noteId}
              rows={3}
              value={note}
              onChange={(event) => {
                setNote(event.target.value);
                if (errorMessage) setErrorMessage(null);
              }}
              aria-required={isReject}
              aria-invalid={errorMessage !== null || isOverLimit}
              aria-describedby={errorMessage ? `${helperId} ${errorId}` : helperId}
              placeholder={
                isReject
                  ? "Explain what the student needs to fix before clearing..."
                  : "Optional note, e.g. All borrowed books returned."
              }
              disabled={submitting}
              className={`w-full resize-y rounded-2xl border bg-surface px-3.5 py-2.5 text-sm leading-relaxed text-ink outline-none transition placeholder:text-muted/80 disabled:cursor-not-allowed disabled:opacity-70 ${
                isOverLimit
                  ? "border-rejected focus:ring-2 focus:ring-rejected/20"
                  : isReject
                    ? "border-line focus:border-rejected focus:ring-2 focus:ring-rejected/15"
                    : "border-line focus:border-approved focus:ring-2 focus:ring-approved/15"
              }`}
            />

            <p id={helperId} className="text-xs leading-relaxed text-muted">
              {isReject
                ? "The student will see this reason on their clearance tracker so they can resolve it."
                : "Leave blank to approve without a note. Once approved, this step leaves your pending queue."}
            </p>
          </div>

          {errorMessage ? (
            <div
              id={errorId}
              role="alert"
              className="rounded-2xl border border-rejected/25 bg-rejected/5 px-3.5 py-2.5 text-sm text-rejected"
            >
              {errorMessage}
            </div>
          ) : null}

          <div className="flex flex-col-reverse gap-2 border-t border-line pt-4 sm:flex-row sm:justify-end">
            <Button
              variant="secondary"
              disabled={submitting}
              onClick={onClose}
              className="w-full sm:w-auto"
            >
              Cancel
            </Button>
            {isReject ? (
              <Button
                type="submit"
                variant="danger"
                disabled={!submitEnabled}
                className="w-full sm:w-auto"
              >
                {submitting ? "Rejecting..." : "Reject step"}
              </Button>
            ) : (
              <button
                type="submit"
                disabled={!submitEnabled}
                className="inline-flex min-h-11 w-full items-center justify-center rounded-full bg-approved px-5 text-sm font-medium text-white transition hover:bg-approved/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-approved disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
              >
                {submitting ? "Approving..." : "Approve step"}
              </button>
            )}
          </div>
        </form>
      ) : null}
    </Modal>
  );
}
