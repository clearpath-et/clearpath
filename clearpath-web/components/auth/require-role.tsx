"use client";

import { usePathname, useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { SessionError, SessionLoading } from "@/components/auth/session-screen";
import { useAuth } from "@/components/auth/auth-provider";
import { guardDecision } from "@/lib/auth";

export function RequireRole({ children }: { children: ReactNode }) {
  const { status, user, error, refresh } = useAuth();
  const pathname = usePathname();
  const router = useRouter();
  const decision = guardDecision(status, user, pathname);

  useEffect(() => {
    if (decision.type === "redirect") {
      router.replace(decision.href);
    }
  }, [decision, router]);

  if (decision.type === "wait" || decision.type === "redirect") {
    return <SessionLoading />;
  }

  if (decision.type === "error") {
    return (
      <SessionError
        message={error ?? "Could not check your session. Try again."}
        onRetry={() => {
          void refresh();
        }}
      />
    );
  }

  return children;
}
