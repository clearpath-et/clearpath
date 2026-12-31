"use client";

import { useEffect, useMemo, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Field, SelectField } from "@/components/ui/field";
import { Modal } from "@/components/ui/modal";
import { Skeleton } from "@/components/ui/skeleton";
import { Toast } from "@/components/ui/toast";
import {
  EMPTY_USER_FORM,
  createAdminUser,
  departmentName,
  disableAdminUser,
  enableAdminUser,
  loadAdminDepartments,
  loadAdminOffices,
  loadAdminUsers,
  needsDepartment,
  needsOffice,
  officeName,
  officesForRole,
  roleLabel,
  validateAdminUserForm,
  type AdminDepartment,
  type AdminOffice,
  type AdminUser,
  type AdminUserFieldErrors,
  type AdminUserFormValues,
} from "@/lib/admin-users";
import type { UserRole } from "@/lib/auth";

type StatusFilter = "all" | "active" | "disabled";
type Phase = "loading" | "ready" | "error";
type PanelToast = { tone: "success" | "error"; title: string; message: string };

const ROLES: UserRole[] = ["OFFICE_STAFF", "DEPARTMENT_HEAD", "REGISTRAR", "ADMIN", "STUDENT"];

export function UsersPanel() {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [loadError, setLoadError] = useState<string | null>(null);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [offices, setOffices] = useState<AdminOffice[]>([]);
  const [departments, setDepartments] = useState<AdminDepartment[]>([]);
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState<StatusFilter>("all");
  const [values, setValues] = useState<AdminUserFormValues>(EMPTY_USER_FORM);
  const [fieldErrors, setFieldErrors] = useState<AdminUserFieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [disableTarget, setDisableTarget] = useState<AdminUser | null>(null);
  const [disabling, setDisabling] = useState(false);
  const [enablingId, setEnablingId] = useState<number | null>(null);
  const [toast, setToast] = useState<PanelToast | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([loadAdminUsers(), loadAdminOffices(), loadAdminDepartments()]).then(
      ([userResult, officeResult, departmentResult]) => {
        if (!active) return;
        if (!userResult.ok) {
          setLoadError(userResult.message);
          setPhase("error");
          return;
        }
        if (!officeResult.ok) {
          setLoadError(officeResult.message);
          setPhase("error");
          return;
        }
        if (!departmentResult.ok) {
          setLoadError(departmentResult.message);
          setPhase("error");
          return;
        }
        setUsers(userResult.users);
        setOffices(officeResult.offices);
        setDepartments(departmentResult.departments);
        setLoadError(null);
        setPhase("ready");
      },
    );
    return () => {
      active = false;
    };
  }, [attempt]);

  const visibleUsers = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return users.filter((user) => {
      if (filter === "active" && !user.active) return false;
      if (filter === "disabled" && user.active) return false;
      if (!needle) return true;
      return (
        user.fullName.toLowerCase().includes(needle) ||
        user.universityId.toLowerCase().includes(needle) ||
        user.email.toLowerCase().includes(needle)
      );
    });
  }, [users, query, filter]);

  const roleOffices = officesForRole(values.role, offices);

  function updateField<K extends keyof AdminUserFormValues>(name: K, value: AdminUserFormValues[K]) {
    setValues((current) => {
      const next = { ...current, [name]: value };
      if (name === "role") {
        next.departmentId = "";
        next.officeId = "";
      }
      return next;
    });
    setFieldErrors((current) => {
      if (!current[name] && name !== "role") return current;
      const next = { ...current };
      delete next[name];
      if (name === "role") {
        delete next.departmentId;
        delete next.officeId;
      }
      return next;
    });
    if (formError) setFormError(null);
  }

  async function handleCreate(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const validation = validateAdminUserForm(values);
    if (!validation.success) {
      setFieldErrors(validation.fieldErrors);
      setFormError("Check the highlighted fields and try again.");
      return;
    }
    setSaving(true);
    setFormError(null);
    const result = await createAdminUser(values);
    setSaving(false);
    if (!result.ok) {
      setFieldErrors(result.fieldErrors);
      setFormError(result.message);
      return;
    }
    setUsers((current) => [...current, result.user].sort((a, b) => a.id - b.id));
    setValues(EMPTY_USER_FORM);
    setFieldErrors({});
    setToast({
      tone: "success",
      title: "Account created",
      message: `${result.user.fullName} can sign in with ${result.user.universityId}.`,
    });
  }

  async function confirmDisable() {
    if (!disableTarget) return;
    setDisabling(true);
    const result = await disableAdminUser(disableTarget.id);
    setDisabling(false);
    if (!result.ok) {
      setToast({ tone: "error", title: "Could not disable", message: result.message });
      return;
    }
    setUsers((current) => current.map((user) => (user.id === result.user.id ? result.user : user)));
    setToast({
      tone: "success",
      title: "Account disabled",
      message: `${result.user.fullName} cannot sign in.`,
    });
    setDisableTarget(null);
  }

  async function handleEnable(user: AdminUser) {
    setEnablingId(user.id);
    const result = await enableAdminUser(user.id);
    setEnablingId(null);
    if (!result.ok) {
      setToast({ tone: "error", title: "Could not enable", message: result.message });
      return;
    }
    setUsers((current) => current.map((item) => (item.id === result.user.id ? result.user : item)));
    setToast({
      tone: "success",
      title: "Account enabled",
      message: `${result.user.fullName} can sign in again.`,
    });
  }

  if (phase === "loading") {
    return (
      <div className="space-y-4" aria-busy="true" aria-live="polite">
        <p className="sr-only">Loading users</p>
        <Skeleton className="h-48" />
        <Skeleton className="h-64" />
      </div>
    );
  }

  if (phase === "error") {
    return (
      <EmptyState
        title="Could not load users"
        detail={loadError ?? "The user list did not answer. Try again in a moment."}
        action={
          <Button
            onClick={() => {
              setPhase("loading");
              setAttempt((value) => value + 1);
            }}
          >
            Try again
          </Button>
        }
      />
    );
  }

  return (
    <div className="flex flex-col gap-6">
      {toast ? (
        <Toast
          tone={toast.tone}
          title={toast.title}
          message={toast.message}
          onDismiss={() => setToast(null)}
        />
      ) : null}

      <Card>
        <h2 className="text-lg font-semibold tracking-tight">Add a person</h2>
        <p className="mt-1 text-sm leading-relaxed text-muted">
          Create a staff account and give it a role. Office names come from the office list.
        </p>
        <form onSubmit={handleCreate} className="mt-5 grid gap-4 sm:grid-cols-2">
          <Field
            id="user-university-id"
            label="University ID"
            value={values.universityId}
            error={fieldErrors.universityId}
            onChange={(event) => updateField("universityId", event.target.value)}
          />
          <Field
            id="user-full-name"
            label="Full name"
            value={values.fullName}
            error={fieldErrors.fullName}
            onChange={(event) => updateField("fullName", event.target.value)}
          />
          <Field
            id="user-email"
            label="Email"
            type="email"
            value={values.email}
            error={fieldErrors.email}
            onChange={(event) => updateField("email", event.target.value)}
          />
          <Field
            id="user-phone"
            label="Phone"
            hint="+251 9XXXXXXXX or 07XXXXXXXX"
            value={values.phone}
            error={fieldErrors.phone}
            onChange={(event) => updateField("phone", event.target.value)}
          />
          <Field
            id="user-password"
            label="Password"
            type="password"
            autoComplete="new-password"
            value={values.password}
            error={fieldErrors.password}
            onChange={(event) => updateField("password", event.target.value)}
          />
          <SelectField
            id="user-role"
            label="Role"
            value={values.role}
            error={fieldErrors.role}
            onChange={(event) => updateField("role", event.target.value as UserRole)}
          >
            {ROLES.map((role) => (
              <option key={role} value={role}>
                {roleLabel(role)}
              </option>
            ))}
          </SelectField>
          {needsDepartment(values.role) ? (
            <SelectField
              id="user-department"
              label="Department"
              value={values.departmentId}
              error={fieldErrors.departmentId}
              onChange={(event) => updateField("departmentId", event.target.value)}
            >
              <option value="">Select a department</option>
              {departments.map((department) => (
                <option key={department.id} value={department.id}>
                  {department.name}
                </option>
              ))}
            </SelectField>
          ) : null}
          {needsOffice(values.role) ? (
            <SelectField
              id="user-office"
              label="Office"
              value={values.officeId}
              error={fieldErrors.officeId}
              onChange={(event) => updateField("officeId", event.target.value)}
            >
              <option value="">Select an office</option>
              {roleOffices.map((office) => (
                <option key={office.id} value={office.id}>
                  {office.name}
                </option>
              ))}
            </SelectField>
          ) : null}
          {formError ? (
            <p className="sm:col-span-2 text-sm text-rejected" role="alert">
              {formError}
            </p>
          ) : null}
          <div className="sm:col-span-2">
            <Button type="submit" disabled={saving}>
              {saving ? "Saving..." : "Create account"}
            </Button>
          </div>
        </form>
      </Card>

      <Card className="overflow-hidden p-0 sm:p-0">
        <div className="flex flex-col gap-4 border-b border-line px-5 py-4 sm:flex-row sm:items-end sm:justify-between sm:px-6">
          <div>
            <h2 className="text-lg font-semibold tracking-tight">People</h2>
            <p className="mt-1 text-sm text-muted">
              {users.length} {users.length === 1 ? "account" : "accounts"}
            </p>
          </div>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <Field
              id="user-search"
              label="Search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Name or university ID"
            />
            <div className="flex flex-wrap gap-2" role="group" aria-label="Account status">
              {(["all", "active", "disabled"] as const).map((value) => (
                <Button
                  key={value}
                  variant={filter === value ? "primary" : "secondary"}
                  onClick={() => setFilter(value)}
                  className="px-3 text-xs"
                >
                  {value === "all" ? "All" : value === "active" ? "Active" : "Disabled"}
                </Button>
              ))}
            </div>
          </div>
        </div>

        {visibleUsers.length === 0 ? (
          <div className="px-5 py-8 sm:px-6">
            {users.length === 0 ? (
              <EmptyState
                title="No accounts yet"
                detail="Use the form above to add the first staff or student account."
              />
            ) : (
              <EmptyState
                title="No matching accounts"
                detail="Try another name, or clear the status filter."
                action={
                  <Button
                    variant="secondary"
                    onClick={() => {
                      setQuery("");
                      setFilter("all");
                    }}
                  >
                    Clear filters
                  </Button>
                }
              />
            )}
          </div>
        ) : (
          <ul>
            {visibleUsers.map((user) => (
              <li
                key={user.id}
                className="flex flex-col gap-3 border-b border-line px-5 py-4 last:border-b-0 sm:flex-row sm:items-center sm:justify-between sm:px-6"
              >
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <p className="font-semibold text-ink">{user.fullName}</p>
                    <span
                      className={`inline-flex min-h-7 items-center rounded-full px-2.5 text-xs font-medium ${
                        user.active ? "bg-approved/10 text-approved" : "bg-rejected/10 text-rejected"
                      }`}
                    >
                      {user.active ? "Active" : "Disabled"}
                    </span>
                  </div>
                  <p className="mt-1 text-sm text-muted">
                    {user.universityId} · {roleLabel(user.role)}
                  </p>
                  <p className="mt-1 text-sm text-ink">
                    {officeName(user.officeId, offices)}
                    {user.departmentId
                      ? ` · ${departmentName(user.departmentId, departments)}`
                      : ""}
                  </p>
                </div>
                {user.active ? (
                  <Button
                    variant="danger"
                    className="px-4 text-xs sm:text-sm"
                    onClick={() => setDisableTarget(user)}
                  >
                    Disable
                  </Button>
                ) : (
                  <Button
                    variant="secondary"
                    className="px-4 text-xs sm:text-sm"
                    disabled={enablingId === user.id}
                    onClick={() => void handleEnable(user)}
                  >
                    {enablingId === user.id ? "Enabling..." : "Enable"}
                  </Button>
                )}
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Modal
        open={disableTarget !== null}
        title="Disable this account?"
        description={
          disableTarget
            ? `${disableTarget.fullName} will not be able to sign in.`
            : undefined
        }
        disableClose={disabling}
        onClose={() => {
          if (!disabling) setDisableTarget(null);
        }}
      >
        <div className="flex flex-wrap gap-3">
          <Button variant="danger" disabled={disabling} onClick={() => void confirmDisable()}>
            {disabling ? "Disabling..." : "Disable account"}
          </Button>
          <Button
            variant="secondary"
            disabled={disabling}
            onClick={() => setDisableTarget(null)}
          >
            Keep active
          </Button>
        </div>
      </Modal>
    </div>
  );
}
