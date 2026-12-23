import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";

export function RoleHome({
  eyebrow,
  title,
  detail,
  emptyTitle,
  emptyDetail,
}: {
  eyebrow: string;
  title: string;
  detail: string;
  emptyTitle: string;
  emptyDetail: string;
}) {
  return (
    <div className="flex flex-col gap-4">
      <Card>
        <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">{eyebrow}</p>
        <h1 className="mt-2 text-2xl font-semibold tracking-tight">{title}</h1>
        <p className="mt-2 max-w-xl text-sm leading-relaxed text-muted">{detail}</p>
      </Card>
      <EmptyState title={emptyTitle} detail={emptyDetail} />
    </div>
  );
}
