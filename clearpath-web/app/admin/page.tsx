import { RoleHome } from "@/components/home/role-home";

export const instant = false;

export default function AdminHomePage() {
  return (
    <RoleHome
      eyebrow="Admin"
      title="Admin home"
      detail="This is the home page for reports, offices, and user accounts."
      emptyTitle="Pick a section"
      emptyDetail="Use the menu to open reports, offices, or users."
    />
  );
}
