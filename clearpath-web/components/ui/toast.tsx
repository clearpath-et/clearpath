"use client";

import { Button } from "@/components/ui/button";

type ToastTone = "info" | "success" | "error";

const TONE: Record<ToastTone, string> = {
  info: "border-primary/20 bg-surface text-ink",
  success: "border-approved/20 bg-surface text-ink",
  error: "border-rejected/20 bg-surface text-ink",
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
      className={`flex items-start justify-between gap-3 rounded-2xl border px-4 py-3 shadow-sm ${TONE[tone]}`}
    >
      <div>
        <p className="text-sm font-semibold">{title}</p>
        <p className="mt-1 text-sm text-muted">{message}</p>
      </div>
      <Button variant="secondary" onClick={onDismiss} aria-label="Dismiss message">
        Dismiss
      </Button>
    </div>
  );
}
