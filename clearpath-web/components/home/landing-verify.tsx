"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Field } from "@/components/ui/field";
import { formatCertificateDate } from "@/lib/ethiopianDate";
import {
  checkCertificate,
  normalizeVerifyCode,
  type VerifyView,
} from "@/lib/verify";

export function LandingVerify() {
  const [code, setCode] = useState("");
  const [checking, setChecking] = useState(false);
  const [result, setResult] = useState<VerifyView | null>(null);
  const ready = Boolean(normalizeVerifyCode(code));

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const next = normalizeVerifyCode(code);
    if (!next) return;
    setChecking(true);
    const view = await checkCertificate(next);
    setResult(view);
    setChecking(false);
  }

  return (
    <div className="rounded-2xl border border-line bg-surface p-5 sm:p-6">
      <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Certificate</p>
      <h2 className="mt-2 text-xl font-semibold tracking-tight">Check a code</h2>
      <p className="mt-1.5 text-sm leading-relaxed text-muted">
        Paste the code from a finished PDF. No account is needed.
      </p>

      <form onSubmit={handleSubmit} className="mt-4 flex flex-col gap-3">
        <Field
          id="landing-verify-code"
          label="Verification code"
          value={code}
          autoCapitalize="characters"
          autoComplete="off"
          spellCheck={false}
          placeholder="CP-2026-AB12CD"
          onChange={(event) => setCode(event.target.value)}
        />
        <Button type="submit" disabled={checking || !ready} className="w-full sm:w-auto">
          {checking ? "Checking..." : "Check code"}
        </Button>
      </form>

      {result ? <LandingVerifyResult view={result} /> : null}
    </div>
  );
}

function LandingVerifyResult({ view }: { view: VerifyView }) {
  if (view.kind === "error") {
    return (
      <section
        aria-live="assertive"
        className="mt-4 rounded-2xl border border-line border-l-4 border-l-pending bg-background px-4 py-3.5"
      >
        <p className="text-sm font-semibold text-pending">Could not check</p>
        <p className="mt-1 text-sm leading-relaxed text-muted">{view.message}</p>
      </section>
    );
  }

  if (view.kind === "invalid") {
    return (
      <section
        aria-live="polite"
        className="mt-4 rounded-2xl border border-line border-l-4 border-l-rejected bg-background px-4 py-3.5"
      >
        <p className="text-lg font-semibold text-rejected">Invalid</p>
        <p className="mt-1 text-sm leading-relaxed text-muted">
          This code is not valid. Check the letters and try again.
        </p>
      </section>
    );
  }

  const issued = view.issuedAt ? formatCertificateDate(view.issuedAt) : null;

  return (
    <section
      aria-live="polite"
      className="mt-4 rounded-2xl border border-line border-l-4 border-l-approved bg-background px-4 py-3.5"
    >
      <p className="text-lg font-semibold text-approved">Valid</p>
      <p className="mt-2 text-base font-semibold text-ink">{view.studentName}</p>
      <p className="mt-1 text-sm text-muted">{issued ?? view.issuedAt ?? "Date not recorded"}</p>
    </section>
  );
}
