import { RoleHome } from "@/components/home/role-home";

export const instant = false;

export default function RegistrarHomePage() {
  return (
    <RoleHome
      eyebrow="Registrar"
      title="Registrar home"
      detail="This is the home page for final approval after every office has signed."
      emptyTitle="Nothing ready yet"
      emptyDetail="Requests that all four offices have approved will show here."
    />
  );
}
