import { UsersPanel } from "@/components/admin/users-panel";

export const instant = false;

export default function AdminUsersPage() {
  return (
    <div className="flex flex-col gap-6">
      <header>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Admin</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight">Users</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
          Add a staff member, see who can sign in, and turn an account off or back on.
        </p>
      </header>
      <UsersPanel />
    </div>
  );
}
