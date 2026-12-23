import { RoleHome } from "@/components/home/role-home";

export const instant = false;

export default function StudentHomePage() {
  return (
    <RoleHome
      eyebrow="Student"
      title="My clearance"
      detail="Start a clearance request and follow each office from this home page."
      emptyTitle="No request yet"
      emptyDetail="When you start a clearance request, its progress will show here."
    />
  );
}
