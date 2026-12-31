"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Field } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { Toast } from "@/components/ui/toast";
import { formatCertificateDate } from "@/lib/ethiopianDate";
import {
  normalizeVerifyCode,
  verifyCertificate,
  type VerifyResult,
} from "@/lib/verify";

type VerifyPanelProps = {
  initialCode?: string;
};

export function VerifyPanel({ initialCode = "" }: VerifyPanelProps) {
  const [codeInput, setCodeInput] = useState(initialCode);
  const [fieldError, setFieldError] = useState<string | null>(null);
  const [loading, setLoading] = useState(Boolean(initialCode.trim()));
  const [checkedCode, setCheckedCode] = useState<string | null>(null);
  const [result, setResult] = useState<VerifyResult | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    const normalized = normalizeVerifyCode(initialCode);
    if (!normalized) return;

    let active = true;
    verifyCertificate(normalized).then((outcome) => {
      if (!active) return;
      setLoading(false);
      if (outcome.ok) {
        setCheckedCode(outcome.code);
        setResult(outcome.result);
      } else {
        setErrorMessage(outcome.message);
      }
    });

    return () => {
      active = false;
    };
  }, [initialCode]);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFieldError(null);
    setErrorMessage(null);

    const normalized = normalizeVerifyCode(codeInput);
    if (!normalized) {
      setFieldError("Enter a certificate code like CP-2026-XXXXXX.");
      return;
    }

    setLoading(true);
    const outcome = await verifyCertificate(normalized);
    setLoading(false);

    if (outcome.ok) {
      setCheckedCode(outcome.code);
      setResult(outcome.result);
    } else {
      setErrorMessage(outcome.message);
    }
  }

  const formattedDate =
    result?.valid && result.issuedAt
      ? formatCertificateDate(result.issuedAt) ?? result.issuedAt
      : null;

  return (
    <div className="flex flex-col gap-6">
      <Card>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
          Certificate check
        </p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">
          Verify a certificate
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-muted">
          Enter a ClearPath verification code or open the QR link from a certificate.
        </p>

        <form noValidate onSubmit={handleSubmit} className="mt-6 flex flex-col gap-4">
          <Field
            id="verify-code"
            name="code"
            label="Certificate code"
            placeholder="CP-2026-AB12CD"
            value={codeInput}
            onChange={(event) => {
              setCodeInput(event.target.value);
              if (fieldError) setFieldError(null);
            }}
            error={fieldError ?? undefined}
            hint="Example: CP-2026-AB12CD"
          />
          <Button type="submit" disabled={loading}>
            {loading ? "Checking..." : "Verify"}
          </Button>
        </form>
      </Card>

      {errorMessage ? (
        <Toast
          tone="error"
          title="Verification unavailable"
          message={errorMessage}
          onDismiss={() => setErrorMessage(null)}
        />
      ) : null}

      {loading ? (
        <Card aria-busy="true" aria-live="polite">
          <p className="sr-only">Checking certificate</p>
          <div className="space-y-3">
            <Skeleton className="h-6 w-24" />
            <Skeleton className="h-5 w-48" />
            <Skeleton className="h-4 w-40" />
          </div>
        </Card>
      ) : result ? (
        <Card
          role="status"
          aria-live="polite"
          className={result.valid ? "border-approved/30" : "border-rejected/30"}
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span
              className={`inline-flex items-center gap-2 rounded-full px-3 py-1 text-xs font-semibold ${
                result.valid
                  ? "bg-approved/10 text-approved"
                  : "bg-rejected/10 text-rejected"
              }`}
            >
              <span
                aria-hidden
                className={`h-2 w-2 rounded-full ${
                  result.valid ? "bg-approved" : "bg-rejected"
                }`}
              />
              {result.valid ? "Valid" : "Invalid"}
            </span>
            {checkedCode ? (
              <span className="font-mono text-xs text-muted">{checkedCode}</span>
            ) : null}
          </div>

          {result.valid ? (
            <dl className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <dt className="text-xs font-medium text-muted uppercase">Student</dt>
                <dd className="mt-1 text-base font-semibold text-ink">{result.studentName}</dd>
              </div>
              <div>
                <dt className="text-xs font-medium text-muted uppercase">Issued</dt>
                <dd className="mt-1 text-base font-medium text-ink">
                  {formattedDate ?? "—"}
                </dd>
              </div>
            </dl>
          ) : (
            <p className="mt-4 text-sm text-muted">
              No valid clearance certificate matches this code.
            </p>
          )}
        </Card>
      ) : null}
    </div>
  );
}
