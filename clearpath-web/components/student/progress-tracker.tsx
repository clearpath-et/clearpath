import Link from "next/link";
import { CertificateDownload } from "@/components/student/certificate-download";
import { RequestSteps } from "@/components/student/request-steps";
import { formatBothCalendars } from "@/lib/ethiopianDate";
import {
  formatRequestStatus,
  requestHref,
  requestTypeLabel,
  trackerHeadline,
  type ClearanceRequestView,
} from "@/lib/request";
import type { RecheckedStep } from "@/lib/step-recheck";

export function ProgressTracker({
  request,
  otherRequests = [],
  onRechecked,
}: {
  request: ClearanceRequestView;
  otherRequests?: ClearanceRequestView[];
  onRechecked?: (officeName: string, recheck: RecheckedStep) => void;
}) {
  const submitted = formatBothCalendars(request.submittedAt);
  const others = otherRequests.filter((item) => item.id !== request.id);

  return (
    <div className="flex flex-col gap-5">
      <header>
        <h1 className="text-2xl font-semibold tracking-tight text-ink sm:text-[1.75rem]">
          {requestTypeLabel(request.type)} clearance
        </h1>
        <p className="mt-1 text-sm text-muted">Academic year {request.academicYear}</p>
        {submitted ? <p className="mt-1 text-sm text-muted">Submitted {submitted}</p> : null}
        <p className="mt-3 max-w-prose text-base leading-relaxed text-ink">
          {trackerHeadline(request)}
        </p>
        <p className="mt-1 text-sm text-muted">{formatRequestStatus(request.status)}</p>
      </header>

      <RequestSteps request={request} onRechecked={onRechecked} />

      <CertificateDownload
        requestId={request.id}
        status={request.status}
        verificationCode={request.verificationCode}
      />

      {others.length > 0 ? (
        <div className="border-t border-line pt-4">
          <p className="text-sm font-medium text-ink">Other requests</p>
          <ul className="mt-2 flex flex-col gap-1">
            {others.map((item) => (
              <li key={item.id}>
                <Link
                  href={requestHref(item.id)}
                  className="inline-flex min-h-11 items-center text-sm font-medium text-primary hover:underline"
                >
                  {requestTypeLabel(item.type)} {item.academicYear}
                </Link>
              </li>
            ))}
          </ul>
        </div>
      ) : null}
    </div>
  );
}
