"use client";

import Link from "next/link";
import { useEffect, useState, useSyncExternalStore } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Field } from "@/components/ui/field";
import { StatusBadge } from "@/components/ui/status-badge";
import { Toast } from "@/components/ui/toast";
import {
  REQUEST_TYPES,
  clearRequestDraft,
  defaultAcademicYear,
  readRequestDraft,
  saveLastRequest,
  saveRequestDraft,
  submitClearanceRequest,
  validateRequestForm,
  type ClearanceRequestView,
  type RequestFieldErrors,
  type RequestFormValues,
  type RequestType,
} from "@/lib/request";

const INITIAL_VALUES: RequestFormValues = {
  type: "",
  academicYear: defaultAcademicYear(),
};

function subscribeToNothing() {
  return () => {};
}

export function RequestForm() {
  const { user } = useAuth();
  const isClient = useSyncExternalStore(subscribeToNothing, () => true, () => false);
  const [values, setValues] = useState<RequestFormValues>(INITIAL_VALUES);
  const [fieldErrors, setFieldErrors] = useState<RequestFieldErrors>({});
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [duplicate, setDuplicate] = useState(false);
  const [created, setCreated] = useState<ClearanceRequestView | null>(null);
  const [draftReady, setDraftReady] = useState(false);

  if (isClient && !draftReady) {
    const draft = readRequestDraft();
    setDraftReady(true);
    if (draft) {
      setValues({
        type: draft.type,
        academicYear: draft.academicYear || defaultAcademicYear(),
      });
    }
  }

  useEffect(() => {
    if (!draftReady || created) return;
    saveRequestDraft(values);
  }, [created, draftReady, values]);

  function updateType(type: RequestType) {
    setValues((prev) => ({ ...prev, type }));
    if (fieldErrors.type) {
      setFieldErrors((prev) => {
        const next = { ...prev };
        delete next.type;
        return next;
      });
    }
    if (errorMessage) setErrorMessage(null);
  }

  function updateYear(academicYear: string) {
    setValues((prev) => ({ ...prev, academicYear }));
    if (fieldErrors.academicYear) {
      setFieldErrors((prev) => {
        const next = { ...prev };
        delete next.academicYear;
        return next;
      });
    }
    if (errorMessage) setErrorMessage(null);
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);
    setDuplicate(false);

    const validation = validateRequestForm(values);
    if (!validation.success) {
      setFieldErrors(validation.fieldErrors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    const outcome = await submitClearanceRequest(validation.data);
    setSubmitting(false);

    if (outcome.ok) {
      clearRequestDraft();
      if (user) saveLastRequest(user.id, outcome.request);
      setCreated(outcome.request);
      return;
    }

    setFieldErrors(outcome.fieldErrors);
    setErrorMessage(outcome.message);
    setDuplicate(outcome.duplicate);
  }

  if (created) {
    return <SubmittedRequest request={created} />;
  }

  return (
    <Card className="overflow-hidden">
      <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Clearance</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">New request</h1>
        <p className="mt-1.5 max-w-md text-sm leading-relaxed text-muted">
          Pick the request type and the academic year. One submit opens Library, Dormitory,
          Cafeteria, and Department together.
        </p>
      </div>

      <div aria-live="polite" aria-atomic="true">
        {errorMessage ? (
          <div className="mb-5">
            <Toast
              tone="error"
              title={duplicate ? "Request already open" : "Could not submit"}
              message={errorMessage}
              onDismiss={() => setErrorMessage(null)}
            />
            {duplicate ? (
              <p className="mt-3 text-sm text-muted">
                You already have an active request for this year. Stay on this page or go back to
                your{" "}
                <Link href="/student" className="font-medium text-primary hover:underline">
                  student home
                </Link>
                .
              </p>
            ) : null}
          </div>
        ) : null}
      </div>

      <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
        <fieldset className="flex flex-col gap-3">
          <legend className="text-sm font-medium text-ink">Request type</legend>
          {REQUEST_TYPES.map((option) => {
            const selected = values.type === option.value;
            return (
              <label
                key={option.value}
                className={`flex min-h-11 cursor-pointer items-start gap-3 rounded-2xl border px-4 py-3 ${
                  selected ? "border-primary bg-primary/5" : "border-line bg-surface"
                }`}
              >
                <input
                  type="radio"
                  name="type"
                  value={option.value}
                  checked={selected}
                  onChange={() => updateType(option.value)}
                  className="mt-1 h-4 w-4 accent-primary"
                />
                <span>
                  <span className="block text-sm font-medium text-ink">{option.label}</span>
                  <span className="mt-1 block text-sm leading-relaxed text-muted">{option.help}</span>
                </span>
              </label>
            );
          })}
          {fieldErrors.type ? (
            <p role="alert" className="text-sm text-rejected">
              {fieldErrors.type}
            </p>
          ) : (
            <p className="text-sm text-muted">Choose the reason that matches this clearance.</p>
          )}
        </fieldset>

        <Field
          id="academic-year"
          name="academicYear"
          label="Academic year"
          inputMode="numeric"
          autoComplete="off"
          placeholder="2026"
          required
          value={values.academicYear}
          onChange={(event) => updateYear(event.target.value)}
          error={fieldErrors.academicYear}
          hint="Use four digits, like 2026. You can have only one active request for that year."
        />

        <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
          <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
            {submitting ? "Submitting..." : "Submit request"}
          </Button>
          <Link href="/student" className="text-sm font-medium text-primary hover:underline">
            Back to home
          </Link>
        </div>
      </form>
    </Card>
  );
}

function SubmittedRequest({ request }: { request: ClearanceRequestView }) {
  const typeLabel =
    REQUEST_TYPES.find((option) => option.value === request.type)?.label ?? request.type;

  return (
    <Card className="overflow-hidden">
      <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Submitted</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">
          {typeLabel} · {request.academicYear}
        </h1>
        <p className="mt-1.5 max-w-md text-sm leading-relaxed text-muted">
          Your request is in progress. Each office starts as Pending. Registrar waits until these
          four approve.
        </p>
      </div>

      <ul className="flex flex-col gap-2">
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

      <div className="mt-5">
        <Link
          href="/student"
          className="inline-flex min-h-11 min-w-11 w-full items-center justify-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90 sm:w-auto"
        >
          Back to home
        </Link>
      </div>
    </Card>
  );
}
