"use client";

import { useLanguage } from "@/components/i18n/language-provider";
import { statusLabel } from "@/lib/i18n";

export type RequestStatus = "pending" | "approved" | "rejected";

const STATUS: Record<RequestStatus, { className: string }> = {
  pending: { className: "bg-pending/10 text-pending" },
  approved: { className: "bg-approved/10 text-approved" },
  rejected: { className: "bg-rejected/10 text-rejected" },
};

export function StatusBadge({ status }: { status: RequestStatus }) {
  const { locale } = useLanguage();
  const item = STATUS[status];
  return (
    <span
      className={`inline-flex min-h-8 items-center rounded-full px-3 text-sm font-medium ${item.className}`}
    >
      {statusLabel(locale, status)}
    </span>
  );
}
