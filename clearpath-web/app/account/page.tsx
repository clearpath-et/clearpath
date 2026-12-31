import type { Metadata } from "next";
import { ChangePasswordForm } from "@/components/account/change-password-form";

export const metadata: Metadata = {
  title: "Account — ClearPath",
  description: "Change your ClearPath password.",
};

export const instant = false;

export default function AccountPage() {
  return <ChangePasswordForm />;
}
