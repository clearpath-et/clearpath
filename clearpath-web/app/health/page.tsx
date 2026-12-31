import { HealthCard } from "@/components/health-card";

export const instant = false;

export default function HealthPage() {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-3xl flex-col px-4 py-6 sm:px-8">
        <h1 className="text-2xl font-semibold tracking-tight">API health</h1>
        <p className="mt-2 text-sm leading-relaxed text-muted">
          This page calls <span className="font-medium text-ink">/api/health</span> on the same
          origin.
        </p>
        <div className="mt-6">
          <HealthCard />
        </div>
      </div>
    </main>
  );
}
