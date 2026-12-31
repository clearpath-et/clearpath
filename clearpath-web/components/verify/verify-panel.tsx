"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Field } from "@/components/ui/field";
import { formatCertificateDate } from "@/lib/ethiopianDate";
import {
  checkCertificate,
  normalizeVerifyCode,
  verifyPagePath,
  type VerifyView,
} from "@/lib/verify";

export function VerifyPanel({ initialCode }: { initialCode?: string }) {
  const router = useRouter();
  const startCode = initialCode ? normalizeVerifyCode(initialCode) : "";
  const [code, setCode] = useState(startCode);
  const [checking, setChecking] = useState(Boolean(startCode));
  const [result, setResult] = useState<VerifyView | null>(null);

  useEffect(() => {
    if (!startCode) return;
    let active = true;
    checkCertificate(startCode).then((view) => {
      if (!active) return;
      setResult(view);
      setChecking(false);
    });
    return () => {
      active = false;
    };
  }, [startCode]);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const next = normalizeVerifyCode(code);
    if (!next) return;
    if (next !== startCode) {
      router.push(verifyPagePath(next));
      return;
    }
    setChecking(true);
    const view = await checkCertificate(next);
    setResult(view);
    setChecking(false);
  }

  return (
    <div className="flex flex-col gap-6">
      <header>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Certificate</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight sm:text-4xl">Check a clearance</h1>
        <p className="mt-3 max-w-md text-sm leading-relaxed text-muted sm:text-base">
          Type the code printed on the PDF, or open the QR link. No account is needed.
        </p>
      </header>

      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <Field
          id="verify-code"
          label="Verification code"
          hint="Looks like CP-2026-AB12CD."
          value={code}
          autoCapitalize="characters"
          autoComplete="off"
          spellCheck={false}
          placeholder="CP-2026-AB12CD"
          onChange={(event) => setCode(event.target.value)}
        />
        <Button type="submit" disabled={checking || !normalizeVerifyCode(code)} className="w-full sm:w-auto">
          {checking ? "Checking..." : "Check code"}
        </Button>
      </form>

      {checking && !result ? (
        <p className="text-sm text-muted" aria-live="polite">
          Checking this code.
        </p>
      ) : null}

      {result ? <VerifyResult view={result} /> : null}
    </div>
  );
}

function VerifyResult({ view }: { view: VerifyView }) {
  if (view.kind === "error") {
    return (
      <section
        aria-live="assertive"
        className="rounded-2xl border border-line border-l-4 border-l-pending bg-surface px-5 py-5"
      >
        <p className="text-lg font-semibold text-pending">Could not check</p>
        <p className="mt-2 text-sm leading-relaxed text-muted">{view.message}</p>
      </section>
    );
  }

  if (view.kind === "invalid") {
    return (
      <section
        aria-live="polite"
        className="rounded-2xl border border-line border-l-4 border-l-rejected bg-surface px-5 py-5"
      >
        <p className="text-3xl font-semibold tracking-tight text-rejected">Invalid</p>
        <p className="mt-2 max-w-md text-sm leading-relaxed text-muted">
          This code is not valid. Check the letters on the certificate and try again.
        </p>
        {view.code ? (
          <p className="mt-4 text-sm font-medium tracking-[0.12em] text-ink">{view.code}</p>
        ) : null}
      </section>
    );
  }

  const issued = view.issuedAt ? formatCertificateDate(view.issuedAt) : null;

  return (
    <section
      aria-live="polite"
      className="rounded-2xl border border-line border-l-4 border-l-approved bg-surface px-5 py-5"
    >
      <p className="text-3xl font-semibold tracking-tight text-approved">Valid</p>
      <p className="mt-4 text-xl font-semibold tracking-tight text-ink">{view.studentName}</p>
      <dl className="mt-4 space-y-3 text-sm">
        <div>
          <dt className="text-muted">Issue date</dt>
          <dd className="mt-1 text-ink">{issued ?? view.issuedAt ?? "Date not recorded"}</dd>
        </div>
        <div>
          <dt className="text-muted">Code</dt>
          <dd className="mt-1 font-medium tracking-[0.12em] text-ink">{view.code}</dd>
        </div>
      </dl>
    </section>
  );
}
