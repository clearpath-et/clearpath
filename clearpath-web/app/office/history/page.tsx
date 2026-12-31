import { HistoryPanel } from "@/components/office/history-panel";

export const instant = false;

export default function OfficeHistoryPage() {
  return (
    <div className="flex flex-col gap-6">
      <header>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Office</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight">History</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          See earlier approvals and rejections for this office, including the comment left for the
          student.
        </p>
      </header>
      <HistoryPanel />
    </div>
  );
}
