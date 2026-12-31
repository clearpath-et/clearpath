import type { Metadata } from "next";
import { VerifyPanel } from "@/components/verify/verify-panel";
import { VerifyShell } from "@/components/verify/verify-shell";

export const metadata: Metadata = {
  title: "Check a certificate — ClearPath",
  description: "Check a ClearPath clearance code without logging in.",
};

export const instant = false;

export default function VerifyPage() {
  return (
    <VerifyShell>
      <VerifyPanel />
    </VerifyShell>
  );
}
