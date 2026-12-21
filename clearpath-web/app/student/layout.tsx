import { RoleShell } from "@/components/layout/role-shell";

export default function StudentLayout({ children }: { children: React.ReactNode }) {
  return <RoleShell role="STUDENT">{children}</RoleShell>;
}
