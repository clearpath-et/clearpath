import { StatusBadge } from "@/components/ui/status-badge";
import { stepBadgeStatus, type ClearanceRequestView } from "@/lib/request";

export function RequestSteps({ request }: { request: ClearanceRequestView }) {
  return (
    <ul className="flex flex-col gap-2">
      {request.steps.map((step) => (
        <li
          key={step.id}
          className="flex min-h-11 items-center justify-between gap-3 rounded-xl border border-line px-3 py-2"
        >
          <span className="text-sm font-medium text-ink">{step.officeName}</span>
          <StatusBadge status={stepBadgeStatus(step.status)} />
        </li>
      ))}
    </ul>
  );
}
