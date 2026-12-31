import { OfficesPanel } from "@/components/admin/offices-panel";

export const instant = false;

export default function AdminOfficesPage() {
  return (
    <div className="flex flex-col gap-6">
      <header>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Admin</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight">Offices</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          These are the offices a request must pass. Add Finance or Sports here without a code
          change. Older requests keep the steps they already have.
        </p>
      </header>
      <OfficesPanel />
    </div>
  );
}
