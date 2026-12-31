"use client";

import { useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Field } from "@/components/ui/field";
import { Toast } from "@/components/ui/toast";
import {
  canSubmitChangePassword,
  submitChangePassword,
  validateChangePasswordForm,
  type ChangePasswordFieldErrors,
  type ChangePasswordFieldName,
  type ChangePasswordValues,
} from "@/lib/password";

const INITIAL_VALUES: ChangePasswordValues = {
  currentPassword: "",
  newPassword: "",
  confirmPassword: "",
};

export function ChangePasswordForm() {
  const { user } = useAuth();
  const [values, setValues] = useState<ChangePasswordValues>(INITIAL_VALUES);
  const [fieldErrors, setFieldErrors] = useState<ChangePasswordFieldErrors>({});
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const canSubmit = canSubmitChangePassword(values);

  function updateField(name: ChangePasswordFieldName, value: string) {
    setValues((prev) => {
      const next = { ...prev, [name]: value };
      if (name === "newPassword" || name === "confirmPassword") {
        setFieldErrors((errors) => {
          const copy = { ...errors };
          delete copy[name];
          if (next.confirmPassword && next.newPassword !== next.confirmPassword) {
            copy.confirmPassword = "The new passwords do not match.";
          } else {
            delete copy.confirmPassword;
          }
          return copy;
        });
      } else if (fieldErrors[name]) {
        setFieldErrors((prevErrors) => {
          const copy = { ...prevErrors };
          delete copy[name];
          return copy;
        });
      }
      return next;
    });
    if (errorMessage) setErrorMessage(null);
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);
    setSuccessMessage(null);

    const validation = validateChangePasswordForm(values);
    if (!validation.success) {
      setFieldErrors(validation.fieldErrors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    const outcome = await submitChangePassword(validation.data);
    setSubmitting(false);

    if (outcome.ok) {
      setValues(INITIAL_VALUES);
      setSuccessMessage(outcome.message);
      return;
    }

    setFieldErrors(outcome.fieldErrors);
    setErrorMessage(outcome.message);
  }

  return (
    <Card className="overflow-hidden">
      <div className="-mx-5 -mt-5 mb-5 border-b border-line bg-background/70 px-5 py-5 sm:-mx-6 sm:-mt-6 sm:mb-6 sm:px-6 sm:py-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Account</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Change password</h1>
        <p className="mt-1.5 max-w-md text-sm leading-relaxed text-muted">
          {user?.name ? `${user.name} is signed in. ` : ""}
          Enter the current password, then a new password twice. You stay logged in after the change.
        </p>
      </div>

      <div aria-live="polite" aria-atomic="true">
        {errorMessage ? (
          <div className="mb-5">
            <Toast
              tone="error"
              title="Could not change password"
              message={errorMessage}
              onDismiss={() => setErrorMessage(null)}
            />
          </div>
        ) : successMessage ? (
          <div className="mb-5">
            <Toast
              tone="success"
              title="Password updated"
              message={successMessage}
              onDismiss={() => setSuccessMessage(null)}
            />
          </div>
        ) : null}
      </div>

      <form noValidate onSubmit={handleSubmit} className="flex max-w-md flex-col gap-4">
        <Field
          id="current-password"
          name="currentPassword"
          type="password"
          label="Current password"
          autoComplete="current-password"
          required
          value={values.currentPassword}
          onChange={(event) => updateField("currentPassword", event.target.value)}
          error={fieldErrors.currentPassword}
        />
        <Field
          id="new-password"
          name="newPassword"
          type="password"
          label="New password"
          autoComplete="new-password"
          required
          value={values.newPassword}
          onChange={(event) => updateField("newPassword", event.target.value)}
          error={fieldErrors.newPassword}
          hint="At least 8 characters."
        />
        <Field
          id="confirm-password"
          name="confirmPassword"
          type="password"
          label="Confirm new password"
          autoComplete="new-password"
          required
          value={values.confirmPassword}
          onChange={(event) => updateField("confirmPassword", event.target.value)}
          error={fieldErrors.confirmPassword}
        />
        <Button type="submit" disabled={!canSubmit || submitting} className="w-full sm:w-auto">
          {submitting ? "Saving..." : "Change password"}
        </Button>
      </form>
    </Card>
  );
}
