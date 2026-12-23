import { RoleHome } from "@/components/home/role-home";

export const instant = false;

export default function OfficeHomePage() {
  return (
    <RoleHome
      eyebrow="Office"
      title="Office queue"
      detail="Review the clearance steps waiting for this office. Staff and the department head use this page."
      emptyTitle="Queue is empty"
      emptyDetail="Pending clearance steps for your office will show here."
    />
  );
}
