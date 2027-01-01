import { Button } from "@/components/ui/button";
import { friendlyApiMessage } from "@/lib/user-message";

export function LoadError({
  title,
  detail,
  onRetry,
}: {
  title: string;
  detail: string;
  onRetry?: () => void;
}) {
  return (
    <div
      role="alert"
      className="rounded-2xl border border-rejected/25 bg-surface px-5 py-8 text-center"
    >
      <span className="mx-auto grid h-11 w-11 place-items-center rounded-full bg-rejected/10 text-lg font-semibold text-rejected">
        !
      </span>
      <p className="mt-4 text-lg font-semibold text-ink">{title}</p>
      <p className="mx-auto mt-2 max-w-sm text-sm leading-relaxed text-muted">
        {friendlyApiMessage(detail, "The server did not answer. Try again.")}
      </p>
      {onRetry ? (
        <div className="mt-5 flex justify-center">
          <Button onClick={onRetry}>Try again</Button>
        </div>
      ) : null}
    </div>
  );
}
