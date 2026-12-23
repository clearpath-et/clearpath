import { RequireRole } from "@/components/auth/require-role";
import { RoleShell } from "@/components/layout/role-shell";

export const instant = false;

export default function DepartmentLayout({ children }: { children: React.ReactNode }) {
  return (
    <RequireRole>
      <RoleShell>{children}</RoleShell>
    </RequireRole>
  );
}
