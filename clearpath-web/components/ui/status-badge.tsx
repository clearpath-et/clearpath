"use client";

import { useLanguage } from "@/components/layout/language-provider";
import { translateStatus } from "@/lib/i18n";

export type RequestStatus = "pending" | "approved" | "rejected";

const STATUS: Record<RequestStatus, { className: string }> = {
  pending: { className: "bg-pending/10 text-pending" },
  approved: { className: "bg-approved/10 text-approved" },
  rejected: { className: "bg-rejected/10 text-rejected" },
};

export function StatusBadge({ status }: { status: RequestStatus }) {
  const { language } = useLanguage();
  const item = STATUS[status];
  return (
    <span
      className={`inline-flex min-h-8 items-center rounded-full px-3 text-sm font-medium ${item.className}`}
    >
      {translateStatus(status, language)}
    </span>
  );
}
