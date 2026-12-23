"use client";

import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";

export function SessionLoading({ message = "Checking your session." }: { message?: string }) {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-3xl flex-col px-4 py-6 sm:px-8">
        <Card>
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Account</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight">Please wait</h1>
          <p className="mt-2 text-sm leading-relaxed text-muted" aria-live="polite">
            {message}
          </p>
          <div className="mt-6 space-y-3" aria-hidden>
            <Skeleton className="h-4 w-40" />
            <Skeleton className="h-4 w-full" />
            <Skeleton className="h-4 w-3/4" />
          </div>
        </Card>
      </div>
    </main>
  );
}

export function SessionError({
  message,
  onRetry,
}: {
  message: string;
  onRetry: () => void;
}) {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-3xl flex-col px-4 py-6 sm:px-8">
        <Card>
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Account</p>
          <h1 className="mt-2 text-2xl font-semibold tracking-tight">Could not open this page</h1>
          <p className="mt-2 text-sm leading-relaxed text-muted" role="alert">
            {message}
          </p>
          <div className="mt-6">
            <Button type="button" onClick={onRetry}>
              Try again
            </Button>
          </div>
        </Card>
      </div>
    </main>
  );
}
