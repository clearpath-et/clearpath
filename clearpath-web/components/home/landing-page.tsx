"use client";

import Link from "next/link";
import { LandingVerify } from "@/components/home/landing-verify";
import { LanguageToggle } from "@/components/i18n/language-toggle";
import { ThemeToggle } from "@/components/theme/theme-toggle";

const STEPS = [
  {
    title: "Submit",
    detail: "A student starts one request for the academic year.",
  },
  {
    title: "Offices decide",
    detail: "Each office approves or rejects that request.",
  },
  {
    title: "Registrar issues a certificate",
    detail: "A finished clearance gets a code anyone can check.",
  },
] as const;

export function LandingPage() {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-6xl flex-col px-4 py-5 sm:px-8 sm:py-6">
        <header className="flex items-center justify-between gap-3">
          <Link href="/" className="flex min-w-0 items-center gap-3">
            <span className="grid h-10 w-10 shrink-0 place-items-center rounded-2xl bg-primary text-white sm:h-11 sm:w-11">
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
            <span className="text-xl font-semibold leading-none tracking-tight sm:text-2xl">
              ClearPath
            </span>
          </Link>
          <div className="flex items-center gap-2">
            <ThemeToggle />
            <LanguageToggle />
            <Link
              href="/login"
              className="inline-flex min-h-11 items-center rounded-full bg-primary px-4 text-sm font-medium text-white hover:bg-primary/90 sm:px-5"
            >
              Log in
            </Link>
          </div>
        </header>

        <section className="grid items-start gap-6 py-6 lg:grid-cols-[minmax(0,1.1fr)_minmax(280px,0.9fr)] lg:gap-12 lg:py-10">
          <div className="max-w-xl">
            <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">
              Campus clearance
            </p>
            <h1 className="mt-3 text-[2rem] leading-[1.08] font-semibold tracking-tight text-balance sm:text-5xl">
              One request. Every office. Zero queues.
            </h1>
            <p className="mt-4 max-w-md text-sm leading-relaxed text-muted sm:text-base">
              Students used to walk office to office for a stamp. ClearPath puts every office on one
              request, then the registrar issues a certificate.
            </p>
            <div className="mt-5 flex flex-wrap gap-3">
              <Link
                href="/login"
                className="inline-flex min-h-11 items-center rounded-full bg-primary px-5 text-sm font-medium text-white hover:bg-primary/90"
              >
                Log in
              </Link>
              <Link
                href="/verify"
                className="inline-flex min-h-11 items-center rounded-full border border-line bg-surface px-5 text-sm font-medium text-ink hover:bg-background"
              >
                Check a certificate
              </Link>
            </div>
          </div>
          <LandingVerify />
        </section>

        <section className="pb-6">
          <h2 className="text-lg font-semibold tracking-tight">How it works</h2>
          <ol className="mt-3 grid gap-2 sm:grid-cols-3">
            {STEPS.map((step, index) => (
              <li
                key={step.title}
                className="rounded-2xl border border-line bg-surface px-4 py-3.5"
              >
                <p className="text-xs font-semibold tracking-[0.16em] text-primary uppercase">
                  Step {index + 1}
                </p>
                <p className="mt-1.5 text-sm font-semibold text-ink">{step.title}</p>
                <p className="mt-1 text-sm leading-relaxed text-muted">{step.detail}</p>
              </li>
            ))}
          </ol>
        </section>

        <footer className="mt-auto flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4 text-sm text-muted">
          <span>One request for every office.</span>
          <span>ClearPath</span>
        </footer>
      </div>
    </main>
  );
}
