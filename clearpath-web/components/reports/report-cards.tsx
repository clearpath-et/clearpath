import { Card } from "@/components/ui/card";
import type { ReportSummary } from "@/lib/reports";

const CARDS: { key: keyof Pick<ReportSummary, "total" | "pending" | "rejected" | "completed">; label: string; tone: string }[] = [
  { key: "total", label: "Total", tone: "text-ink" },
  { key: "pending", label: "Pending", tone: "text-pending" },
  { key: "rejected", label: "Rejected", tone: "text-rejected" },
  { key: "completed", label: "Completed", tone: "text-approved" },
];

export function ReportCards({ summary }: { summary: ReportSummary }) {
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      {CARDS.map((card) => (
        <Card key={card.key} className="p-4 sm:p-5">
          <p className="text-sm font-medium text-muted">{card.label}</p>
          <p className={`mt-2 text-3xl font-semibold tracking-tight ${card.tone}`}>{summary[card.key]}</p>
        </Card>
      ))}
    </div>
  );
}
