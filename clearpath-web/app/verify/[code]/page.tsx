import type { Metadata } from "next";
import { VerifyPanel } from "@/components/verify/verify-panel";
import { VerifyShell } from "@/components/verify/verify-shell";

export const metadata: Metadata = {
  title: "Certificate check — ClearPath",
  description: "See whether this ClearPath clearance code is valid.",
};

export const instant = false;

export default async function VerifyCodePage({
  params,
}: {
  params: Promise<{ code: string }>;
}) {
  const { code } = await params;
  return (
    <VerifyShell>
      <VerifyPanel key={code} initialCode={decodeURIComponent(code)} />
    </VerifyShell>
  );
}
