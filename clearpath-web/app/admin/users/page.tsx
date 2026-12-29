import type { Metadata } from "next";
import { UsersPanel } from "@/components/admin/users-panel";

export const metadata: Metadata = {
  title: "Users — ClearPath",
  description: "Add staff accounts, assign offices, and enable or disable user access.",
};

export default function AdminUsersPage() {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex max-w-5xl flex-col gap-6 px-4 py-6 sm:px-8">
        <header>
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Admin</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight">Users</h1>
          <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">
            Add staff accounts, assign their office, and enable or disable sign-in access.
          </p>
        </header>
        <UsersPanel />
      </div>
    </main>
  );
}
