"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Field, SelectField } from "@/components/ui/field";
import { Toast } from "@/components/ui/toast";
import {
  DEFAULT_DEPARTMENTS,
  loadDepartments,
  submitRegistration,
  validateRegisterForm,
  type DepartmentOption,
  type RegisterFieldErrors,
  type RegisterFieldName,
  type RegisterFormValues,
} from "@/lib/register";

const INITIAL_VALUES: RegisterFormValues = {
  universityId: "",
  fullName: "",
  email: "",
  phone: "",
  departmentId: "",
  password: "",
};

export function RegisterForm() {
  const router = useRouter();
  const [values, setValues] = useState<RegisterFormValues>(INITIAL_VALUES);
  const [fieldErrors, setFieldErrors] = useState<RegisterFieldErrors>({});
  const [departments, setDepartments] = useState<DepartmentOption[]>(DEFAULT_DEPARTMENTS);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    loadDepartments().then((list) => {
      if (active) setDepartments(list);
    });
    return () => {
      active = false;
    };
  }, []);

  function updateField(name: RegisterFieldName, value: string) {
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

    const validation = validateRegisterForm(values);
    if (!validation.success) {
      setFieldErrors(validation.fieldErrors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);

    const outcome = await submitRegistration(validation.data);
    if (outcome.ok) {
      router.push(outcome.redirectTo);
      router.refresh();
      return;
    }

    setSubmitting(false);
    setFieldErrors(outcome.fieldErrors);
    setErrorMessage(outcome.message);
  }

  return (
    <Card>
      <div className="mb-6">
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Student</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight sm:text-3xl">Create account</h1>
        <p className="mt-2 text-sm leading-relaxed text-muted">
          Register with your university details to start and track your clearance request.
        </p>
      </div>

      {errorMessage ? (
        <div className="mb-6">
          <Toast
            tone="error"
            title="Could not create account"
            message={errorMessage}
            onDismiss={() => setErrorMessage(null)}
          />
        </div>
      ) : null}

      <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field
            id="university-id"
            name="universityId"
            label="University ID"
            placeholder="UGR/1001/16"
            autoComplete="username"
            required
            value={values.universityId}
            onChange={(event) => updateField("universityId", event.target.value)}
            error={fieldErrors.universityId}
            hint="Use the ID printed on your student card."
          />

          <Field
            id="full-name"
            name="fullName"
            label="Full name"
            placeholder="Selam Tesfaye"
            autoComplete="name"
            required
            value={values.fullName}
            onChange={(event) => updateField("fullName", event.target.value)}
            error={fieldErrors.fullName}
          />

          <Field
            id="email"
            name="email"
            type="email"
            label="Email"
            placeholder="selam@clearpath.local"
            autoComplete="email"
            required
            value={values.email}
            onChange={(event) => updateField("email", event.target.value)}
            error={fieldErrors.email}
          />

          <Field
            id="phone"
            name="phone"
            type="tel"
            label="Phone"
            placeholder="+251 911000101"
            autoComplete="tel"
            required
            value={values.phone}
            onChange={(event) => updateField("phone", event.target.value)}
            error={fieldErrors.phone}
            hint="Format: +251 9XXXXXXXX or 07XXXXXXXX."
          />

          <SelectField
            id="department"
            name="departmentId"
            label="Department"
            required
            value={values.departmentId}
            onChange={(event) => updateField("departmentId", event.target.value)}
            error={fieldErrors.departmentId}
          >
            <option value="">Select department</option>
            {departments.map((dept) => (
              <option key={dept.id} value={String(dept.id)}>
                {dept.name} ({dept.code})
              </option>
            ))}
          </SelectField>

          <Field
            id="password"
            name="password"
            type="password"
            label="Password"
            autoComplete="new-password"
            required
            value={values.password}
            onChange={(event) => updateField("password", event.target.value)}
            error={fieldErrors.password}
            hint="At least 8 characters."
          />
        </div>

        <div className="flex flex-wrap items-center justify-between gap-4 pt-2">
          <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
            {submitting ? "Creating account..." : "Register"}
          </Button>
          <p className="text-sm text-muted">
            Already have an account?{" "}
            <Link href="/login" className="font-medium text-primary hover:underline">
              Log in
            </Link>
          </p>
        </div>
      </form>
    </Card>
  );
}
