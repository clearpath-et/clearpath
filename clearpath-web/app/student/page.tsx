import { Card } from "@/components/ui/card";

export default function StudentHomePage() {
  return (
    <Card>
      <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Student</p>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight">My clearance</h1>
      <p className="mt-2 text-sm text-muted">
        Start a clearance request and track each office approval from here.
      </p>
    </Card>
  );
}
