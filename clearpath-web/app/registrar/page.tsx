import { Card } from "@/components/ui/card";

export default function RegistrarPage() {
  return (
    <Card>
      <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Registrar</p>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight">Final approval</h1>
      <p className="mt-2 text-sm text-muted">
        Approve completed clearance requests and issue certificates.
      </p>
    </Card>
  );
}
