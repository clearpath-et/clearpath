"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { officeTypeLabel } from "@/lib/admin-offices";
import { loadAdminOffices, type AdminOffice } from "@/lib/admin-users";

type Phase = "loading" | "ready" | "error";

export function OfficesPanel() {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [loadError, setLoadError] = useState<string | null>(null);
  const [offices, setOffices] = useState<AdminOffice[]>([]);

  useEffect(() => {
    let active = true;
    loadAdminOffices().then((result) => {
      if (!active) return;
      if (!result.ok) {
        setLoadError(result.message);
        setPhase("error");
        return;
      }
      setOffices(result.offices);
      setLoadError(null);
      setPhase("ready");
    });
    return () => {
      active = false;
    };
  }, [attempt]);

  if (phase === "loading") {
    return (
      <div className="grid gap-4 sm:grid-cols-2" aria-busy="true" aria-live="polite">
        <p className="sr-only">Loading offices</p>
        <Skeleton className="h-28" />
        <Skeleton className="h-28" />
        <Skeleton className="h-28" />
        <Skeleton className="h-28" />
      </div>
    );
  }

  if (phase === "error") {
    return (
      <EmptyState
        title="Could not load offices"
        detail={loadError ?? "The office list did not answer. Try again in a moment."}
        action={
          <Button
            onClick={() => {
              setPhase("loading");
              setAttempt((value) => value + 1);
            }}
          >
            Try again
          </Button>
        }
      />
    );
  }

  if (offices.length === 0) {
    return (
      <EmptyState
        title="No offices yet"
        detail="The office list is empty. Staff accounts need an office before they can review a step."
      />
    );
  }

  return (
    <ul className="grid gap-4 sm:grid-cols-2">
      {offices.map((office) => (
        <li key={office.id}>
          <Card>
            <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
              {officeTypeLabel(office.type)}
            </p>
            <h2 className="mt-2 text-2xl font-semibold tracking-tight">{office.name}</h2>
            <p className="mt-2 text-sm leading-relaxed text-muted">
              This office is on the clearance path. Names here come from the office list.
            </p>
          </Card>
        </li>
      ))}
    </ul>
  );
}
