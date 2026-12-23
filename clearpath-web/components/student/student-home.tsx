"use client";

import Link from "next/link";
import { useSyncExternalStore } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { StatusBadge } from "@/components/ui/status-badge";
import {
  REQUEST_TYPES,
  readLastRequestJson,
  readClearanceRequest,
  type ClearanceRequestView,
} from "@/lib/request";

const OFFICES = ["Library", "Dormitory", "Cafeteria", "Department"];

function subscribeToNothing() {
  return () => {};
}

export function StudentHome() {
  const { user } = useAuth();
  const firstName = user?.name?.trim().split(/\s+/)[0] || "there";
  const lastRequestJson = useSyncExternalStore(
    subscribeToNothing,
    () => (user ? readLastRequestJson(user.id) : ""),
    () => "",
  );
  const lastRequest = lastRequestJson ? readClearanceRequestJson(lastRequestJson) : null;

  return (
    <div className="flex flex-col gap-4">
      <Card className="overflow-hidden">
        <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Student</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">
            Hi, {firstName}
          </h1>
          <p className="mt-1.5 max-w-xl text-sm leading-relaxed text-muted">
            Start one clearance request for this academic year. Library, Dormitory, Cafeteria, and
            Department each get a pending step. Registrar opens only after those four offices
            approve.
          </p>
        </div>

        <ol className="grid gap-2 sm:grid-cols-2">
          {OFFICES.map((office, index) => (
            <li
              key={office}
              className="flex min-h-11 items-center gap-3 rounded-xl border border-line bg-background px-3"
            >
              <span className="grid h-7 w-7 place-items-center rounded-full bg-primary/10 text-xs font-semibold text-primary">
                {index + 1}
              </span>
              <span className="text-sm font-medium text-ink">{office}</span>
            </li>
          ))}
        </ol>

        <div className="mt-5">
          <Link
            href="/student/new"
            className="inline-flex min-h-11 min-w-11 w-full items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90 sm:w-auto"
          >
            New request
          </Link>
        </div>
      </Card>

      {lastRequest ? (
        <CurrentRequest request={lastRequest} />
      ) : (
        <EmptyState
          title="No request yet"
          detail="When you submit a clearance request, its four office steps will start here as Pending."
          action={
            <Link
              href="/student/new"
              className="inline-flex min-h-11 items-center rounded-full px-5 text-sm font-medium text-primary hover:underline"
            >
              Start a request
            </Link>
          }
        />
      )}
    </div>
  );
}

function readClearanceRequestJson(raw: string): ClearanceRequestView | null {
  try {
    return readClearanceRequest(JSON.parse(raw) as unknown);
  } catch {
    return null;
  }
}

function CurrentRequest({ request }: { request: ClearanceRequestView }) {
  const typeLabel =
    REQUEST_TYPES.find((option) => option.value === request.type)?.label ?? request.type;

  return (
    <Card>
      <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Current request</p>
      <h2 className="mt-2 text-xl font-semibold tracking-tight">
        {typeLabel} · {request.academicYear}
      </h2>
      <p className="mt-1.5 text-sm leading-relaxed text-muted">
        In progress. Each office starts as Pending.
      </p>
      <ul className="mt-4 flex flex-col gap-2">
        {request.steps.map((step) => (
          <li
            key={step.id}
            className="flex min-h-11 items-center justify-between gap-3 rounded-xl border border-line px-3 py-2"
          >
            <span className="text-sm font-medium text-ink">{step.officeName}</span>
            <StatusBadge status="pending" />
          </li>
        ))}
      </ul>
    </Card>
  );
}
