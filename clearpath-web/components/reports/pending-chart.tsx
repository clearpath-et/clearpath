import { Card } from "@/components/ui/card";
import type { OfficePending } from "@/lib/reports";

export function PendingChart({ offices }: { offices: OfficePending[] }) {
  const max = Math.max(0, ...offices.map((office) => office.pending));
  const bottleneck = offices.reduce<OfficePending | null>((current, office) => {
    if (!current || office.pending > current.pending) return office;
    return current;
  }, null);

  return (
    <Card>
      <h2 className="text-lg font-semibold">Where requests get stuck</h2>
      <p className="mt-1 text-sm text-muted">Pending requests at each office.</p>
      {bottleneck && bottleneck.pending > 0 ? (
        <p className="mt-3 text-sm font-medium text-pending">
          Bottleneck: {bottleneck.name} ({bottleneck.pending})
        </p>
      ) : (
        <p className="mt-3 text-sm text-muted">No office is holding a pending request.</p>
      )}
      <ul className="mt-5 space-y-4">
        {offices.map((office) => {
          const width = max === 0 ? 0 : Math.round((office.pending / max) * 100);
          return (
            <li key={office.id}>
              <div className="flex items-baseline justify-between gap-3 text-sm">
                <span className="font-medium text-ink">{office.name}</span>
                <span className="tabular-nums text-muted">{office.pending}</span>
              </div>
              <div className="mt-2 h-3 overflow-hidden rounded-full bg-line" aria-hidden>
                <div
                  className="h-full rounded-full bg-pending"
                  style={{ width: `${width}%` }}
                />
              </div>
            </li>
          );
        })}
      </ul>
    </Card>
  );
}
