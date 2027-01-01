"use client";

import Link from "next/link";
import { useAuth } from "@/components/auth/auth-provider";
import { LanguageToggle } from "@/components/i18n/language-toggle";
import { ThemeToggle } from "@/components/theme/theme-toggle";
import { homeForRole } from "@/lib/auth";

export function VerifyShell({ children }: { children: React.ReactNode }) {
  const { status, user } = useAuth();
  const signedIn = status === "authenticated" && user;

  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-3xl flex-col px-4 py-6 sm:px-8">
        <header className="mb-10 flex items-center justify-between gap-4">
          <Link href={signedIn ? homeForRole(user.role) : "/"} className="flex items-center gap-3">
            <span className="grid h-11 w-11 place-items-center rounded-2xl bg-primary text-white">
              <svg viewBox="0 0 32 32" className="h-6 w-6" fill="none" aria-hidden>
                <path
                  d="M8 24c0-7.5 2.2-9.5 8.5-9.5H24"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                />
                <circle cx="24" cy="14.5" r="2" fill="currentColor" />
                <circle cx="8" cy="24" r="1.6" fill="currentColor" />
              </svg>
            </span>
            <span className="text-2xl font-semibold leading-none tracking-tight">ClearPath</span>
          </Link>
          <div className="flex items-center gap-3">
            <ThemeToggle />
            <LanguageToggle />
            {signedIn ? (
              <Link
                href={homeForRole(user.role)}
                className="text-sm font-medium text-primary hover:underline"
              >
                Back
              </Link>
            ) : (
              <Link href="/login" className="text-sm font-medium text-primary hover:underline">
                Log in
              </Link>
            )}
          </div>
        </header>

        {children}

        <footer className="mt-auto flex flex-wrap items-center justify-between gap-3 border-t border-line pt-5 text-sm text-muted">
          <span>Public certificate check</span>
          <span>ClearPath</span>
        </footer>
      </div>
    </main>
  );
}
