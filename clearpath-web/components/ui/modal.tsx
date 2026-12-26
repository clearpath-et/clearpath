"use client";

import { useEffect, useId, useRef, type ReactNode } from "react";
import { Button } from "@/components/ui/button";

export function Modal({
  open,
  title,
  description,
  disableClose = false,
  onClose,
  children,
}: {
  open: boolean;
  title: string;
  description?: string;
  disableClose?: boolean;
  onClose: () => void;
  children: ReactNode;
}) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const descriptionId = useId();

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    if (open && !dialog.open) dialog.showModal();
    if (!open && dialog.open) dialog.close();
  }, [open]);

  useEffect(() => {
    if (!open) return;
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        event.preventDefault();
        if (!disableClose) onClose();
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, disableClose, onClose]);

  return (
    <dialog
      ref={dialogRef}
      aria-labelledby={titleId}
      aria-describedby={description ? descriptionId : undefined}
      className="m-auto w-[min(100%-1.5rem,30rem)] overflow-hidden rounded-3xl border border-line bg-surface p-0 text-ink shadow-xl backdrop:bg-ink/45 backdrop:backdrop-blur-[2px] motion-safe:open:animate-[cp-modal-in_160ms_ease-out]"
      onClose={() => {
        if (!disableClose) onClose();
      }}
      onCancel={(event) => {
        event.preventDefault();
        if (!disableClose) onClose();
      }}
      onClick={(event) => {
        if (!disableClose && event.target === dialogRef.current) {
          onClose();
        }
      }}
    >
      <div className="flex items-start justify-between gap-4 border-b border-line px-5 py-4 sm:px-6">
        <div className="min-w-0">
          <h2 id={titleId} className="text-lg font-semibold tracking-tight text-ink">
            {title}
          </h2>
          {description ? (
            <p id={descriptionId} className="mt-1 text-sm text-muted">
              {description}
            </p>
          ) : null}
        </div>
        <Button
          variant="secondary"
          disabled={disableClose}
          onClick={onClose}
          aria-label="Close dialog"
          className="shrink-0 px-4"
        >
          Close
        </Button>
      </div>
      <div className="px-5 py-5 sm:px-6">{children}</div>
    </dialog>
  );
}
