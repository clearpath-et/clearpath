import { ReportsPanel } from "@/components/reports/reports-panel";

export const instant = false;

export default function AdminReportsPage() {
  return (
    <div className="flex flex-col gap-6">
      <header>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Admin</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight">Reports</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          Totals for every request, and the office where the most requests are still waiting.
        </p>
      </header>
      <ReportsPanel />
    </div>
  );
}
