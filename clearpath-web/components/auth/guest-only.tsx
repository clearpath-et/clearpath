"use client";

import { useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { SessionLoading } from "@/components/auth/session-screen";
import { useAuth } from "@/components/auth/auth-provider";
import { homeForRole } from "@/lib/auth";

export function GuestOnly({ children }: { children: ReactNode }) {
  const { status, user } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (status === "authenticated" && user) {
      router.replace(homeForRole(user.role));
    }
  }, [status, user, router]);

  if (status === "loading" || status === "authenticated") {
    return <SessionLoading message="Checking whether you are already signed in." />;
  }

  return children;
}
