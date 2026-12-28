"use client";

import { useId, useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { StatusBadge } from "@/components/ui/status-badge";
import { requestTypeLabel } from "@/lib/request";
import {
  MAX_FINALIZE_NOTE_LENGTH,
  finalizeClearanceRequest,
  validateFinalizeNote,
  type FinalizeResult,
  type RegistrarQueueItem,
} from "@/lib/registrar";

export function FinalizeDialog({
  item,
  onClose,
  onFinalized,
}: {
  item: RegistrarQueueItem | null;
  onClose: () => void;
  onFinalized: (item: RegistrarQueueItem, result: FinalizeResult) => void;
}) {
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const noteId = useId();
  const helperId = useId();
  const errorId = useId();

  const trimmedLength = note.trim().length;
  const isOverLimit = trimmedLength > MAX_FINALIZE_NOTE_LENGTH;
  const canSubmit = !submitting && !isOverLimit;

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!item || submitting) return;

    const validation = validateFinalizeNote(note);
    if (!validation.ok) {
      setErrorMessage(validation.message);
      return;
    }

    setSubmitting(true);
    setErrorMessage(null);
    const outcome = await finalizeClearanceRequest(item.requestId, note);
    setSubmitting(false);

    if (!outcome.ok) {
      setErrorMessage(outcome.message);
      return;
    }

    onFinalized(item, outcome.result);
  }

  return (
    <Modal
      open={item !== null}
      title="Give final approval"
      description={
        item
          ? "Completes this clearance request and generates a certificate verification code."
          : undefined
      }
      disableClose={submitting}
      onClose={onClose}
    >
      {item ? (
        <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-5">
          <div className="rounded-2xl border border-line bg-background/70 px-4 py-3.5">
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0">
                <p className="truncate font-semibold text-ink">{item.studentName}</p>
                <p className="mt-0.5 text-xs tabular-nums text-muted">
                  {item.universityId}
                  {item.departmentName ? ` · ${item.departmentName}` : ""}
                </p>
              </div>
              <StatusBadge status="pending" />
            </div>
            <p className="mt-2.5 border-t border-line pt-2.5 text-xs text-muted">
              {requestTypeLabel(item.requestType)} · Academic year {item.academicYear} ·{" "}
              {item.approvedSteps} of {item.totalSteps} offices approved
            </p>
          </div>

          <div className="flex flex-col gap-2">
            <div className="flex items-baseline justify-between gap-2">
              <label htmlFor={noteId} className="text-sm font-medium text-ink">
                Registrar note <span className="font-normal text-muted">(optional)</span>
              </label>
              <span
                className={`text-xs tabular-nums ${
                  isOverLimit ? "font-medium text-rejected" : "text-muted"
                }`}
              >
                {trimmedLength} / {MAX_FINALIZE_NOTE_LENGTH}
              </span>
            </div>

            <textarea
              id={noteId}
              rows={3}
              value={note}
              onChange={(event) => {
                setNote(event.target.value);
                if (errorMessage) setErrorMessage(null);
              }}
              aria-invalid={errorMessage !== null || isOverLimit}
              aria-describedby={errorMessage ? `${helperId} ${errorId}` : helperId}
              placeholder="Optional note recorded in the audit log, e.g. Cleared for graduation."
              disabled={submitting}
              className={`w-full resize-y rounded-2xl border bg-surface px-3.5 py-2.5 text-sm leading-relaxed text-ink outline-none transition placeholder:text-muted/80 disabled:cursor-not-allowed disabled:opacity-70 ${
                isOverLimit
                  ? "border-rejected focus:ring-2 focus:ring-rejected/20"
                  : "border-line focus:border-primary focus:ring-2 focus:ring-primary/15"
              }`}
            />

            <p id={helperId} className="text-xs leading-relaxed text-muted">
              Final approval marks this request completed and issues a unique verification code
              for the student&apos;s clearance certificate.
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
            <button
              type="submit"
              disabled={!canSubmit}
              className="inline-flex min-h-11 w-full items-center justify-center rounded-full bg-approved px-5 text-sm font-medium text-white transition hover:bg-approved/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-approved disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
            >
              {submitting ? "Finalizing..." : "Give final approval"}
            </button>
          </div>
        </form>
      ) : null}
    </Modal>
  );
}
