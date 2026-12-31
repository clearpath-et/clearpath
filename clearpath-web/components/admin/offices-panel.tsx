"use client";

import { FormEvent, useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Field } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { Toast } from "@/components/ui/toast";
import {
  createAdminOffice,
  officeTypeFromName,
  officeTypeLabel,
} from "@/lib/admin-offices";
import { loadAdminOffices, type AdminOffice } from "@/lib/admin-users";

type Phase = "loading" | "ready" | "error";
type PanelToast = { tone: "success" | "error"; title: string; message: string };

export function OfficesPanel() {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [loadError, setLoadError] = useState<string | null>(null);
  const [offices, setOffices] = useState<AdminOffice[]>([]);
  const [name, setName] = useState("");
  const [type, setType] = useState("");
  const [formError, setFormError] = useState<string | null>(null);
  const [nameError, setNameError] = useState<string | undefined>();
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<PanelToast | null>(null);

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

  async function onCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedName = name.trim();
    const nextType = type.trim() || officeTypeFromName(trimmedName);
    if (trimmedName.length < 2) {
      setNameError("Enter an office name.");
      setFormError(null);
      return;
    }
    setSaving(true);
    setNameError(undefined);
    setFormError(null);
    const result = await createAdminOffice(trimmedName, nextType);
    setSaving(false);
    if (!result.ok) {
      setFormError(result.message);
      setToast({ tone: "error", title: "Office not added", message: result.message });
      return;
    }
    setOffices((current) => [...current, result.office]);
    setName("");
    setType("");
    setToast({
      tone: "success",
      title: "Office added",
      message: `${result.office.name} will appear on the next student request. Older requests keep the steps they already have.`,
    });
  }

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

  return (
    <div className="flex flex-col gap-6">
      <Card>
        <h2 className="text-lg font-semibold tracking-tight">Add an office</h2>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          A new office such as Finance or Sports joins every new request. Registrar stays the
          last step, after every office has approved.
        </p>
        <form className="mt-4 grid gap-4 sm:grid-cols-[1fr_1fr_auto] sm:items-end" onSubmit={onCreate}>
          <Field
            id="office-name"
            label="Office name"
            value={name}
            error={nameError}
            onChange={(event) => setName(event.target.value)}
            placeholder="Finance"
            autoComplete="off"
          />
          <Field
            id="office-type"
            label="Type"
            hint="Leave blank to use the name, for example FINANCE."
            value={type}
            onChange={(event) => setType(event.target.value)}
            placeholder="FINANCE"
            autoComplete="off"
          />
          <Button type="submit" disabled={saving}>
            {saving ? "Saving..." : "Add office"}
          </Button>
        </form>
        {formError ? (
          <p className="mt-3 text-sm text-rejected" role="alert">
            {formError}
          </p>
        ) : null}
      </Card>

      {offices.length === 0 ? (
        <EmptyState
          title="No offices yet"
          detail="The office list is empty. Staff accounts need an office before they can review a step."
        />
      ) : (
        <ul className="grid gap-4 sm:grid-cols-2">
          {offices.map((office) => (
            <li key={office.id}>
              <Card>
                <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
                  {officeTypeLabel(office.type)}
                </p>
                <h2 className="mt-2 text-2xl font-semibold tracking-tight">{office.name}</h2>
                <p className="mt-2 text-sm leading-relaxed text-muted">
                  {office.type === "REGISTRAR"
                    ? "Registrar stays the final step after every office approves."
                    : "This office is on the clearance path. Names here come from the office list."}
                </p>
              </Card>
            </li>
          ))}
        </ul>
      )}

      {toast ? (
        <div className="fixed right-4 bottom-4 z-20 w-[min(24rem,calc(100%-2rem))]">
          <Toast
            tone={toast.tone}
            title={toast.title}
            message={toast.message}
            onDismiss={() => setToast(null)}
          />
        </div>
      ) : null}
    </div>
  );
}
