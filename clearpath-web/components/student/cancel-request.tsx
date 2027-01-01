"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { canCancelRequest, cancelClearanceRequest } from "@/lib/cancel";
import type { ClearanceRequestView } from "@/lib/request";

export function CancelRequest({
  request,
  onCancelled,
}: {
  request: ClearanceRequestView;
  onCancelled: (request: ClearanceRequestView) => void;
}) {
  const [open, setOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  if (!canCancelRequest(request)) {
    return null;
  }

  async function confirmCancel() {
    if (saving) return;
    setSaving(true);
    setErrorMessage(null);
    const result = await cancelClearanceRequest(request.id);
    setSaving(false);
    if (!result.ok) {
      setErrorMessage(result.message);
      return;
    }
    setOpen(false);
    onCancelled(result.request);
  }

  return (
    <>
      <Button variant="danger" onClick={() => setOpen(true)}>
        Cancel
      </Button>
      <Modal
        open={open}
        title="Cancel this request?"
        description="No office has decided yet. Cancelling stops this clearance request."
        disableClose={saving}
        onClose={() => {
          if (!saving) {
            setOpen(false);
            setErrorMessage(null);
          }
        }}
      >
        <p className="text-sm leading-relaxed text-muted">
          You can submit a new request later for this academic year.
        </p>
        {errorMessage ? (
          <p role="alert" className="mt-3 text-sm font-medium text-rejected">
            {errorMessage}
          </p>
        ) : null}
        <div className="mt-5 flex flex-col gap-2 sm:flex-row sm:justify-end">
          <Button
            variant="secondary"
            disabled={saving}
            onClick={() => {
              setOpen(false);
              setErrorMessage(null);
            }}
          >
            Keep request
          </Button>
          <Button variant="danger" disabled={saving} onClick={() => void confirmCancel()}>
            {saving ? "Cancelling..." : "Confirm cancel"}
          </Button>
        </div>
      </Modal>
    </>
  );
}
