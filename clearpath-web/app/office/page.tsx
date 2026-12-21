import { Card } from "@/components/ui/card";

export default function OfficeQueuePage() {
  return (
    <Card>
      <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Office</p>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight">Clearance queue</h1>
      <p className="mt-2 text-sm text-muted">
        Review pending student clearance steps for your office or department.
      </p>
    </Card>
  );
}
