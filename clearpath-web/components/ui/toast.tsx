"use client";

import { Button } from "@/components/ui/button";

type ToastTone = "info" | "success" | "error";

const TONE: Record<ToastTone, string> = {
  info: "border-line border-l-primary bg-surface text-ink",
  success: "border-line border-l-approved bg-surface text-ink",
  error: "border-line border-l-rejected bg-surface text-ink",
};

export function Toast({
  tone = "info",
  title,
  message,
  onDismiss,
}: {
  tone?: ToastTone;
  title: string;
  message: string;
  onDismiss: () => void;
}) {
  return (
    <div
      role={tone === "error" ? "alert" : "status"}
      className={`flex items-start justify-between gap-3 rounded-2xl border border-l-4 px-4 py-3.5 shadow-lg motion-safe:animate-[cp-toast-in_180ms_ease-out] ${TONE[tone]}`}
    >
      <div className="min-w-0">
        <p className="text-sm font-semibold text-ink">{title}</p>
        <p className="mt-0.5 text-sm leading-snug text-muted">{message}</p>
      </div>
      <Button
        variant="secondary"
        onClick={onDismiss}
        aria-label="Dismiss message"
        className="shrink-0 px-3.5 text-xs"
      >
        Dismiss
      </Button>
    </div>
  );
}
