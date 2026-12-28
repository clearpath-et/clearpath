import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { RequestTracker } from "@/components/requests/request-tracker";
import { Skeleton } from "@/components/ui/skeleton";

export const metadata: Metadata = {
  title: "Request tracker — ClearPath",
  description: "Track office approvals and download your completed clearance certificate.",
};

function RequestDetailSkeleton() {
  return (
    <div className="space-y-4" aria-busy="true" aria-live="polite">
      <Skeleton className="h-28" />
      <Skeleton className="h-64" />
    </div>
  );
}

async function RequestDetailContent({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const requestId = Number(id);
  if (!Number.isInteger(requestId) || requestId < 1) {
    notFound();
  }

  return (
    <>
      <header className="mb-6 flex items-center justify-between gap-4">
        <Link href="/" className="text-xl font-semibold tracking-tight text-ink">
          ClearPath
        </Link>
        <span className="text-sm text-muted">Request #{requestId}</span>
      </header>

      <RequestTracker requestId={requestId} />
    </>
  );
}

export default function RequestDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-3xl flex-col px-4 py-6 sm:px-8">
        <Suspense fallback={<RequestDetailSkeleton />}>
          <RequestDetailContent params={params} />
        </Suspense>
      </div>
    </main>
  );
}
