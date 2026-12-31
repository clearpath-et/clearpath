import type { Metadata } from "next";
import Link from "next/link";
import { VerifyPanel } from "@/components/verify/verify-panel";

export const metadata: Metadata = {
  title: "Verify certificate — ClearPath",
  description: "Check whether a ClearPath clearance certificate code is valid.",
};

export const instant = false;

export default async function VerifyCodePage({
  params,
}: {
  params: Promise<{ code: string }>;
}) {
  const { code } = await params;
  const decoded = safeDecode(code);

  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-2xl flex-col px-4 py-6 sm:px-8">
        <header className="mb-8 flex items-center justify-between gap-4">
          <Link href="/" className="flex items-center gap-3">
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
          <Link href="/login" className="text-sm font-medium text-primary hover:underline">
            Log in
          </Link>
        </header>

        <VerifyPanel initialCode={decoded} />

        <footer className="mt-auto flex flex-wrap items-center justify-between gap-3 border-t border-line pt-5 text-sm text-muted">
          <span>Public certificate verification</span>
          <span>ClearPath</span>
        </footer>
      </div>
    </main>
  );
}

function safeDecode(value: string): string {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}
