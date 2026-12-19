export type RequestStatus = "pending" | "approved" | "rejected";

const STATUS: Record<RequestStatus, { label: string; className: string }> = {
  pending: { label: "Pending", className: "bg-pending/10 text-pending" },
  approved: { label: "Approved", className: "bg-approved/10 text-approved" },
  rejected: { label: "Rejected", className: "bg-rejected/10 text-rejected" },
};

export function StatusBadge({ status }: { status: RequestStatus }) {
  const item = STATUS[status];
  return (
    <span
      className={`inline-flex min-h-8 items-center rounded-full px-3 text-sm font-medium ${item.className}`}
    >
      {item.label}
    </span>
  );
}
