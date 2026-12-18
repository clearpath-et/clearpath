"use client";

import { useEffect, useState } from "react";
import { checkHealth, type HealthReport } from "@/lib/health";

export default function Home() {
  const [report, setReport] = useState<HealthReport | "checking">("checking");

  useEffect(() => {
    let active = true;
    checkHealth().then((result) => {
      if (active) setReport(result);
    });
    return () => {
      active = false;
    };
  }, []);

  const message = report === "checking" ? "Checking" : report === "ok" ? "ok" : "not ok";

  return (
    <main className="flex min-h-screen items-center justify-center bg-white text-neutral-950">
      <p role="status" aria-live="polite" className="text-3xl font-semibold tracking-tight">
        {message}
      </p>
    </main>
  );
}
