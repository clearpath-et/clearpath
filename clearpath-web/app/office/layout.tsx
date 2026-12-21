import { RoleShell } from "@/components/layout/role-shell";

export default function OfficeLayout({ children }: { children: React.ReactNode }) {
  return <RoleShell role="OFFICE_STAFF">{children}</RoleShell>;
}
