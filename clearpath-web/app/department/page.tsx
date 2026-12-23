import { RoleHome } from "@/components/home/role-home";

export const instant = false;

export default function DepartmentHomePage() {
  return (
    <RoleHome
      eyebrow="Department head"
      title="Department home"
      detail="This is the home page for the department head. The office queue stays one click away."
      emptyTitle="No department work yet"
      emptyDetail="Student requests waiting on your department will show here."
    />
  );
}
