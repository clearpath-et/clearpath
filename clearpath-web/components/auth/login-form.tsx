"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Field } from "@/components/ui/field";
import { Toast } from "@/components/ui/toast";
import {
  submitLogin,
  validateLoginForm,
  type LoginFieldErrors,
  type LoginFieldName,
  type LoginFormValues,
} from "@/lib/login";

const INITIAL_VALUES: LoginFormValues = {
  identifier: "",
  password: "",
};

const DEMO_ACCOUNTS = [
  { label: "Student Selam", identifier: "UGR/1001/16", password: "Selam123!" },
  { label: "Library staff", identifier: "LIB/0001", password: "Library123!" },
] as const;

export function LoginForm() {
  const router = useRouter();
  const { refresh } = useAuth();
  const searchParams = useSearchParams();
  const justRegistered = searchParams.get("registered") === "1";
  const [values, setValues] = useState<LoginFormValues>(INITIAL_VALUES);
  const [fieldErrors, setFieldErrors] = useState<LoginFieldErrors>({});
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [showRegistered, setShowRegistered] = useState(justRegistered);

  function updateField(name: LoginFieldName, value: string) {
    setValues((prev) => ({ ...prev, [name]: value }));
    if (fieldErrors[name]) {
      setFieldErrors((prev) => {
        const next = { ...prev };
        delete next[name];
        return next;
      });
    }
    if (errorMessage) setErrorMessage(null);
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);
    setShowRegistered(false);

    const validation = validateLoginForm(values);
    if (!validation.success) {
      setFieldErrors(validation.fieldErrors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);

    const outcome = await submitLogin(validation.data);
    if (outcome.ok) {
      await refresh();
      router.replace(outcome.redirectTo);
      router.refresh();
      return;
    }

    setSubmitting(false);
    setFieldErrors(outcome.fieldErrors);
    setErrorMessage(outcome.message);
  }

  return (
    <Card className="overflow-hidden">
      <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Account</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Log in</h1>
        <p className="mt-1.5 max-w-md text-sm leading-relaxed text-muted">
          Use your university ID or email, then your password. After you sign in as a student, you
          can start a clearance request from your home page.
        </p>
      </div>

      <div aria-live="polite" aria-atomic="true">
        {errorMessage ? (
          <div className="mb-5">
            <Toast
              tone="error"
              title="Could not log in"
              message={errorMessage}
              onDismiss={() => setErrorMessage(null)}
            />
          </div>
        ) : showRegistered ? (
          <div className="mb-5">
            <Toast
              tone="success"
              title="Account created"
              message="Log in with the university ID or email you just registered."
              onDismiss={() => setShowRegistered(false)}
            />
          </div>
        ) : null}
      </div>

      <div className="mb-5 rounded-2xl border border-line bg-background/80 p-4">
        <p className="text-sm font-medium text-ink">Demo accounts</p>
        <p className="mt-1 text-sm leading-relaxed text-muted">
          Fill a seeded login, then press Log in. The student account can submit a request.
        </p>
        <div className="mt-3 flex flex-wrap gap-2">
          {DEMO_ACCOUNTS.map((account) => (
            <Button
              key={account.identifier}
              type="button"
              variant="secondary"
              className="px-4"
              onClick={() => {
                setValues({ identifier: account.identifier, password: account.password });
                setFieldErrors({});
                setErrorMessage(null);
              }}
            >
              {account.label}
            </Button>
          ))}
        </div>
      </div>

      <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-4">
        <Field
          id="login-identifier"
          name="identifier"
          label="University ID or email"
          placeholder="UGR/1001/16"
          autoComplete="username"
          required
          value={values.identifier}
          onChange={(event) => updateField("identifier", event.target.value)}
          error={fieldErrors.identifier}
          hint="Students use the ID on the student card. Staff can use email."
        />

        <Field
          id="login-password"
          name="password"
          type="password"
          label="Password"
          autoComplete="current-password"
          required
          value={values.password}
          onChange={(event) => updateField("password", event.target.value)}
          error={fieldErrors.password}
        />

        <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
          <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
            {submitting ? "Signing in..." : "Log in"}
          </Button>
          <p className="text-sm text-muted">
            Need an account?{" "}
            <Link href="/register" className="font-medium text-primary hover:underline">
              Register
            </Link>
          </p>
        </div>
      </form>
    </Card>
  );
}
