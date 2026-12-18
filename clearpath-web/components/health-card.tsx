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
    phase === "ok" ? "text-moss" : phase === "not-ok" ? "text-clay" : "text-pine";

  return (
    <section className="rounded-[28px] border border-line bg-card p-6 shadow-[0_28px_70px_-36px_rgba(20,63,52,0.55)] sm:p-8">
      <div className="flex items-center justify-between gap-4 text-xs font-medium tracking-[0.22em] text-ink/55 uppercase">
        <span>Live check</span>
        <span>GET /api/health</span>
      </div>

      <div className="mt-8 flex items-start gap-4">
        <span
          aria-hidden
          className={`mt-3 h-3 w-3 shrink-0 rounded-full ${
            phase === "ok" ? "bg-moss" : phase === "not-ok" ? "bg-clay" : "bg-pine/50 motion-safe:animate-pulse"
          }`}
        />
        <div>
          <p role="status" aria-live="polite" aria-busy={phase === "checking"} className={`font-display text-6xl leading-none tracking-tight sm:text-7xl ${tone}`}>
            {copy.title}
          </p>
          <p className="mt-4 max-w-xs text-base leading-relaxed text-ink/75">{copy.detail}</p>
        </div>
      </div>

      <button
        type="button"
        onClick={() => {
          setPhase("checking");
          setAttempt((value) => value + 1);
        }}
        disabled={phase === "checking"}
        className="mt-10 inline-flex h-11 items-center rounded-full bg-pine px-5 text-sm font-medium text-sand transition hover:bg-pine/90 focus-visible:outline-2 focus-visible:outline-offset-3 focus-visible:outline-pine disabled:cursor-wait disabled:opacity-60"
      >
        {phase === "checking" ? "Checking" : "Check again"}
      </button>
    </section>
  );
}
