"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";

import { useAuth } from "@/components/auth/auth-provider";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Field } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { Toast } from "@/components/ui/toast";
import {
  REQUEST_TYPES,
  clearRequestDraft,
  defaultAcademicYear,
  findActiveRequestForYear,
  loadMyRequests,
  readRequestDraft,
  requestHref,
  saveLastRequest,
  saveRequestDraft,
  submitClearanceRequest,
  validateRequestForm,
  type RequestFieldErrors,
  type RequestFormValues,
  type RequestType,
} from "@/lib/request";

const INITIAL_VALUES: RequestFormValues = {
  type: "",
  academicYear: defaultAcademicYear(),
};

export function RequestForm() {
  const router = useRouter();
  const { user } = useAuth();
  const [values, setValues] = useState<RequestFormValues>(INITIAL_VALUES);
  const [fieldErrors, setFieldErrors] = useState<RequestFieldErrors>({});
  const [submitting, setSubmitting] = useState(false);
  const [opening, setOpening] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [duplicate, setDuplicate] = useState(false);
  const [existingHref, setExistingHref] = useState<string | null>(null);
  const [draftReady, setDraftReady] = useState(false);
  const draftSaved =
    draftReady && Boolean(values.type || values.academicYear !== defaultAcademicYear());

  if (user && !draftReady) {
    const draft = readRequestDraft(user.id);
    setDraftReady(true);
    if (draft) {
      setValues({
        type: draft.type,
        academicYear: draft.academicYear || defaultAcademicYear(),
      });
    }
  }

  useEffect(() => {
    if (!user || !draftReady || opening) return;
    if (!values.type && values.academicYear === defaultAcademicYear()) return;
    saveRequestDraft(user.id, values);
  }, [draftReady, opening, user, values]);

  function updateType(type: RequestType) {
    setValues((prev) => ({ ...prev, type }));
    if (fieldErrors.type) {
      setFieldErrors((prev) => {
        const next = { ...prev };
        delete next.type;
        return next;
      });
    }
    if (errorMessage) {
      setErrorMessage(null);
      setDuplicate(false);
      setExistingHref(null);
    }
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
    if (errorMessage) {
      setErrorMessage(null);
      setDuplicate(false);
      setExistingHref(null);
    }
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);
    setDuplicate(false);
    setExistingHref(null);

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
      if (user) {
        clearRequestDraft(user.id);
        saveLastRequest(user.id, outcome.request);
      }
      setOpening(true);
      router.replace(requestHref(outcome.request.id));
      return;
    }

    setFieldErrors(outcome.fieldErrors);
    setErrorMessage(outcome.message);
    setDuplicate(outcome.duplicate);

    if (outcome.duplicate) {
      const mine = await loadMyRequests();
      if (mine.ok) {
        const existing = findActiveRequestForYear(mine.requests, validation.data.academicYear);
        if (existing) {
          setExistingHref(requestHref(existing.id));
        }
      }
    }
  }

  if (!draftReady) {
    return (
      <Card className="flex flex-col gap-3">
        <Skeleton className="h-4 w-24" />
        <Skeleton className="h-8 w-48" />
        <Skeleton className="h-20 w-full" />
        <Skeleton className="h-20 w-full" />
        <Skeleton className="h-11 w-full" />
      </Card>
    );
  }

  if (opening) {
    return (
      <Card className="flex flex-col gap-3">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Submitted</p>
        <h1 className="text-2xl font-semibold tracking-tight">Opening your request</h1>
        <p className="text-sm leading-relaxed text-muted">
          The draft is cleared. Your four office steps are ready to review.
        </p>
        <Skeleton className="h-11 w-full" />
      </Card>
    );
  }

  return (
    <Card className="overflow-hidden">
      <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-4 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Clearance</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">New request</h1>
        <p className="mt-1.5 max-w-md text-sm leading-relaxed text-muted">
          Choose the type and year, then submit. This page keeps what you type if the connection
          drops or you refresh.
        </p>
      </div>

      <div aria-live="polite" aria-atomic="true">
        {errorMessage ? (
          <div className="mb-5">
            <Toast
              tone="error"
              title={duplicate ? "Request already open" : "Could not submit"}
              message={errorMessage}
              onDismiss={() => {
                setErrorMessage(null);
                setDuplicate(false);
                setExistingHref(null);
              }}
            />
            {duplicate ? (
              <p className="mt-3 text-sm text-muted">
                You already have an active request for this year.{" "}
                <Link
                  href={existingHref ?? "/student/requests"}
                  className="font-medium text-primary hover:underline"
                >
                  {existingHref ? "Open that request" : "See your requests"}
                </Link>
                .
              </p>
            ) : null}
          </div>
        ) : draftSaved ? (
          <p className="mb-4 text-sm text-muted">Draft saved on this device.</p>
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
                className={`flex min-h-11 cursor-pointer items-start gap-3 rounded-2xl border px-3 py-3 sm:px-4 ${
                  selected ? "border-primary bg-primary/5" : "border-line bg-surface"
                }`}
              >
                <input
                  type="radio"
                  name="type"
                  value={option.value}
                  checked={selected}
                  onChange={() => updateType(option.value)}
                  className="mt-1 h-4 w-4 shrink-0 accent-primary"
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

        <div className="flex flex-col gap-3 pt-1 sm:flex-row sm:flex-wrap sm:items-center sm:justify-between">
          <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
            {submitting ? "Submitting..." : "Submit request"}
          </Button>
          <Link href="/student" className="text-center text-sm font-medium text-primary hover:underline sm:text-left">
            Back to home
          </Link>
        </div>
      </form>
    </Card>
  );
}
