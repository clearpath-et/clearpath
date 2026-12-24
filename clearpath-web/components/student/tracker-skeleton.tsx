import { Skeleton } from "@/components/ui/skeleton";

export function TrackerSkeleton() {
  return (
    <div aria-busy="true" aria-live="polite" className="flex flex-col gap-4">
      <p className="sr-only">Loading the clearance tracker.</p>
      <Skeleton className="h-7 w-48" />
      <Skeleton className="h-4 w-64 max-w-full" />
      <ol className="mt-2 flex flex-col gap-5">
        {["Library", "Dormitory", "Cafeteria", "Department"].map((office) => (
          <li key={office} className="grid grid-cols-[1.75rem_minmax(0,1fr)] gap-x-3">
            <Skeleton className="h-7 w-7 rounded-full" />
            <div className="flex flex-col gap-2">
              <Skeleton className="h-5 w-32" />
              <Skeleton className="h-4 w-full" />
              <Skeleton className="h-4 w-40" />
            </div>
          </li>
        ))}
      </ol>
    </div>
  );
}
