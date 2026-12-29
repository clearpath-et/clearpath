"use client";

import { useEffect, useMemo, useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Field, SelectField } from "@/components/ui/field";
import { Modal } from "@/components/ui/modal";
import { Skeleton } from "@/components/ui/skeleton";
import {
  createAdminUser,
  loadAdminUsers,
  loadOffices,
  updateUserActive,
  type AdminUser,
  type OfficeItem,
  type UserRole,
} from "@/lib/admin-users";

type Phase = "loading" | "ready" | "error";

const ROLE_OPTIONS: { value: UserRole; label: string; needsOffice: boolean }[] = [
  { value: "OFFICE_STAFF", label: "Office staff", needsOffice: true },
  { value: "DEPARTMENT_HEAD", label: "Department head", needsOffice: true },
  { value: "REGISTRAR", label: "Registrar", needsOffice: true },
  { value: "ADMIN", label: "Admin", needsOffice: false },
  { value: "STUDENT", label: "Student", needsOffice: false },
];

const ROLE_LABEL: Record<string, string> = {
  OFFICE_STAFF: "Office staff",
  DEPARTMENT_HEAD: "Department head",
  REGISTRAR: "Registrar",
  ADMIN: "Admin",
  STUDENT: "Student",
};

export function UsersPanel() {
  const [attempt, setAttempt] = useState(0);
  const [phase, setPhase] = useState<Phase>("loading");
  const [loadError, setLoadError] = useState("Could not load users.");
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [offices, setOffices] = useState<OfficeItem[]>([]);
  const [search, setSearch] = useState("");
  const [actionError, setActionError] = useState<string | null>(null);
  const [togglingId, setTogglingId] = useState<number | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [universityId, setUniversityId] = useState("");
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [role, setRole] = useState<UserRole>("OFFICE_STAFF");
  const [officeId, setOfficeId] = useState<string>("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([loadAdminUsers(), loadOffices()])
      .then(([loadedUsers, loadedOffices]) => {
        if (!active) return;
        setUsers(loadedUsers);
        setOffices(loadedOffices);
        if (loadedOffices.length > 0) {
          setOfficeId((current) => current || String(loadedOffices[0].id));
        }
        setPhase("ready");
      })
      .catch((error: unknown) => {
        if (!active) return;
        setLoadError(error instanceof Error ? error.message : "Could not load users.");
        setPhase("error");
      });
    return () => {
      active = false;
    };
  }, [attempt]);

  const filteredUsers = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return users;
    return users.filter(
      (user) =>
        user.fullName.toLowerCase().includes(q) ||
        user.universityId.toLowerCase().includes(q) ||
        (user.officeName ?? "").toLowerCase().includes(q),
    );
  }, [users, search]);

  const roleRequiresOffice =
    ROLE_OPTIONS.find((item) => item.value === role)?.needsOffice ?? false;

  function openCreateModal() {
    setFormError(null);
    setUniversityId("");
    setFullName("");
    setEmail("");
    setPhone("");
    setPassword("");
    setRole("OFFICE_STAFF");
    setOfficeId(offices.length > 0 ? String(offices[0].id) : "");
    setModalOpen(true);
  }

  async function handleCreateSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setFormError(null);
    try {
      const parsedOfficeId =
        officeId && (roleRequiresOffice || officeId !== "") ? Number(officeId) : null;
      const created = await createAdminUser({
        universityId: universityId.trim(),
        fullName: fullName.trim(),
        email: email.trim(),
        phone: phone.trim(),
        password,
        role,
        officeId: Number.isFinite(parsedOfficeId) ? parsedOfficeId : null,
      });
      setUsers((prev) => [created, ...prev]);
      setModalOpen(false);
    } catch (error: unknown) {
      setFormError(error instanceof Error ? error.message : "Could not create user.");
    } finally {
      setSubmitting(false);
    }
  }

  async function handleToggleActive(user: AdminUser) {
    setTogglingId(user.id);
    setActionError(null);
    try {
      const updated = await updateUserActive(user.id, !user.active);
      setUsers((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
    } catch (error: unknown) {
      setActionError(error instanceof Error ? error.message : "Could not update user status.");
    } finally {
      setTogglingId(null);
    }
  }

  if (phase === "loading") {
    return (
      <div className="space-y-4" aria-busy="true" aria-live="polite">
        <p className="sr-only">Loading users</p>
        <Skeleton className="h-16" />
        <Skeleton className="h-64" />
      </div>
    );
  }

  if (phase === "error") {
    return (
      <EmptyState
        title="Could not load users"
        detail={loadError}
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
    <div className="space-y-4">
      <Card>
        <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div className="w-full sm:max-w-xs">
            <Field
              id="user-search"
              label="Search"
              placeholder="Name, university ID, or office"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>
          <Button onClick={openCreateModal}>Add user</Button>
        </div>

        {actionError && (
          <p
            role="alert"
            className="mt-4 rounded-xl border border-rejected/30 bg-rejected/10 px-4 py-3 text-sm text-rejected"
          >
            {actionError}
          </p>
        )}
      </Card>

      {filteredUsers.length === 0 ? (
        <EmptyState
          title="No matching users"
          detail="Try a different search or add a new staff account."
        />
      ) : (
        <Card className="overflow-x-auto p-0 sm:p-0">
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="border-b border-line text-xs font-medium tracking-wider text-muted uppercase">
                <th className="px-5 py-3.5">Name</th>
                <th className="px-5 py-3.5">University ID</th>
                <th className="px-5 py-3.5">Role</th>
                <th className="px-5 py-3.5">Office</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-line">
              {filteredUsers.map((user) => (
                <tr key={user.id} className="align-middle">
                  <td className="px-5 py-3.5 font-medium text-ink">{user.fullName}</td>
                  <td className="px-5 py-3.5 font-mono text-ink">{user.universityId}</td>
                  <td className="px-5 py-3.5 text-muted">
                    {ROLE_LABEL[user.role] ?? user.role}
                  </td>
                  <td className="px-5 py-3.5 text-muted">{user.officeName ?? "—"}</td>
                  <td className="px-5 py-3.5">
                    <span
                      className={`inline-flex min-h-8 items-center rounded-full px-3 text-xs font-medium ${
                        user.active
                          ? "bg-approved/10 text-approved"
                          : "bg-rejected/10 text-rejected"
                      }`}
                    >
                      {user.active ? "Active" : "Disabled"}
                    </span>
                  </td>
                  <td className="px-5 py-3.5 text-right">
                    <Button
                      variant={user.active ? "danger" : "secondary"}
                      disabled={togglingId === user.id}
                      onClick={() => handleToggleActive(user)}
                    >
                      {togglingId === user.id
                        ? "Saving..."
                        : user.active
                          ? "Disable"
                          : "Enable"}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      <Modal open={modalOpen} title="Add user" onClose={() => setModalOpen(false)}>
        <form onSubmit={handleCreateSubmit} className="space-y-4">
          <Field
            id="create-university-id"
            label="University ID"
            placeholder="LIB/0002"
            value={universityId}
            onChange={(event) => setUniversityId(event.target.value)}
            required
          />
          <Field
            id="create-full-name"
            label="Full name"
            placeholder="Biniyam Tesfaye"
            value={fullName}
            onChange={(event) => setFullName(event.target.value)}
            required
          />
          <Field
            id="create-email"
            label="Email"
            type="email"
            placeholder="biniyam@clearpath.local"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
          />
          <Field
            id="create-phone"
            label="Phone"
            placeholder="+251 911000222"
            value={phone}
            onChange={(event) => setPhone(event.target.value)}
            required
          />
          <SelectField
            id="create-role"
            label="Role"
            value={role}
            onChange={(event) => setRole(event.target.value as UserRole)}
          >
            {ROLE_OPTIONS.map((item) => (
              <option key={item.value} value={item.value}>
                {item.label}
              </option>
            ))}
          </SelectField>
          <SelectField
            id="create-office"
            label="Office"
            value={officeId}
            onChange={(event) => setOfficeId(event.target.value)}
            required={roleRequiresOffice}
          >
            {!roleRequiresOffice && <option value="">None</option>}
            {offices.map((office) => (
              <option key={office.id} value={String(office.id)}>
                {office.name}
              </option>
            ))}
          </SelectField>
          <Field
            id="create-password"
            label="Password"
            type="password"
            hint="At least 8 characters."
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            required
          />

          {formError && (
            <p role="alert" className="text-sm text-rejected">
              {formError}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={submitting}>
              {submitting ? "Creating..." : "Create user"}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
