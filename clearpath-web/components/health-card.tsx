"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { checkHealth, type HealthReport } from "@/lib/health";

type Phase = "checking" | HealthReport;

const COPY: Record<Phase, { title: string; detail: string }> = {
  checking: {
    title: "Checking",
    detail: "Asking /api/health on this site.",
  },
  ok: {
    title: "ok",
    detail: "The API answered.",
  },
  "not-ok": {
    title: "not ok",
    detail: "The API did not answer.",
  },
};

export function HealthCard() {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("checking");

  useEffect(() => {
    let active = true;
    checkHealth().then((result) => {
      if (active) setPhase(result);
    });
    return () => {
      active = false;
    };
  }, [attempt]);

  const copy = COPY[phase];
  const tone =
    phase === "ok" ? "text-approved" : phase === "not-ok" ? "text-rejected" : "text-pending";

  return (
    <Card>
      <div className="flex items-center justify-between gap-4 text-xs font-medium tracking-[0.18em] text-muted uppercase">
        <span>Live check</span>
        <span>GET /api/health</span>
      </div>

      {phase === "checking" ? (
        <div className="mt-8 space-y-3">
          <Skeleton className="h-10 w-40" />
          <Skeleton className="h-4 w-52" />
        </div>
      ) : null}

      <div className={`mt-8 flex items-start gap-4 ${phase === "checking" ? "sr-only" : ""}`}>
        <span
          aria-hidden
          className={`mt-3 h-3 w-3 shrink-0 rounded-full ${
            phase === "ok" ? "bg-approved" : phase === "not-ok" ? "bg-rejected" : "bg-pending"
          }`}
        />
        <div>
          <p role="status" aria-live="polite" aria-busy={phase === "checking"} className={`text-5xl leading-none font-semibold tracking-tight sm:text-6xl ${tone}`}>
            {copy.title}
          </p>
          <p className="mt-4 max-w-xs text-base leading-relaxed text-muted">{copy.detail}</p>
        </div>
      </div>

      <Button
        className="mt-8"
        onClick={() => {
          setPhase("checking");
          setAttempt((value) => value + 1);
        }}
        disabled={phase === "checking"}
      >
        {phase === "checking" ? "Checking" : "Check again"}
      </Button>
    </Card>
  );
}
