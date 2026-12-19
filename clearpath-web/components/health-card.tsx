"use client";

import { useEffect, useState } from "react";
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
    <section className="rounded-2xl border border-line bg-surface p-5 sm:p-7">
      <div className="flex items-center justify-between gap-4 text-xs font-medium tracking-[0.18em] text-muted uppercase">
        <span>Live check</span>
        <span>GET /api/health</span>
      </div>

      {phase === "checking" ? (
        <div className="mt-8 space-y-3" aria-hidden>
          <div className="h-10 w-40 animate-pulse rounded-lg bg-line" />
          <div className="h-4 w-52 animate-pulse rounded bg-line" />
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

      <button
        type="button"
        onClick={() => {
          setPhase("checking");
          setAttempt((value) => value + 1);
        }}
        disabled={phase === "checking"}
        className="mt-8 inline-flex h-11 items-center rounded-full bg-primary px-5 text-sm font-medium text-white transition hover:bg-primary/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-primary disabled:cursor-wait disabled:opacity-60"
      >
        {phase === "checking" ? "Checking" : "Check again"}
      </button>
    </section>
  );
}
