export type ClearanceRequestStatus =
  | "DRAFT"
  | "SUBMITTED"
  | "IN_PROGRESS"
  | "READY_FOR_REGISTRAR"
  | "COMPLETED"
  | "CANCELLED";

export type ClearanceStepStatus = "PENDING" | "APPROVED" | "REJECTED";

export type CertificateSummary = {
  id: number;
  verificationCode: string;
  issuedAt: string;
};

export type ClearanceStepItem = {
  id: number;
  officeId: number;
  officeName: string;
  officeType: string;
  status: ClearanceStepStatus;
  comment: string | null;
  decidedAt: string | null;
};

export type ClearanceRequestDetail = {
  id: number;
  studentId: number;
  studentName: string;
  universityId: string;
  type: string;
  academicYear: string;
  status: ClearanceRequestStatus;
  submittedAt: string | null;
  completedAt: string | null;
  steps: ClearanceStepItem[];
  certificate: CertificateSummary | null;
};

export async function loadClearanceRequest(requestId: number): Promise<ClearanceRequestDetail> {
  const response = await fetch(`/api/requests/${requestId}`, {
    method: "GET",
    credentials: "include",
    cache: "no-store",
    headers: { Accept: "application/json" },
  });

  const body: unknown = await response.json().catch(() => null);
  if (!response.ok || !isRequestEnvelope(body)) {
    const message =
      isErrorEnvelope(body) ? body.error : "Could not load the clearance request.";
    throw new Error(message);
  }
  return body.data;
}

export async function downloadCertificatePdf(
  certificateId: number,
  verificationCode: string,
): Promise<void> {
  const response = await fetch(`/api/certificates/${certificateId}/pdf`, {
    method: "GET",
    credentials: "include",
    cache: "no-store",
    headers: { Accept: "application/pdf" },
  });

  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message =
      isErrorEnvelope(body) ? body.error : "Could not download the certificate PDF.";
    throw new Error(message);
  }

  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = `clearpath-certificate-${verificationCode}.pdf`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

function isRequestEnvelope(
  body: unknown,
): body is { success: true; data: ClearanceRequestDetail } {
  if (typeof body !== "object" || body === null) return false;
  const envelope = body as { success?: unknown; data?: unknown };
  if (envelope.success !== true || typeof envelope.data !== "object" || envelope.data === null) {
    return false;
  }
  const data = envelope.data as ClearanceRequestDetail;
  return (
    typeof data.id === "number" &&
    typeof data.status === "string" &&
    Array.isArray(data.steps)
  );
}

function isErrorEnvelope(body: unknown): body is { success: false; error: string } {
  if (typeof body !== "object" || body === null) return false;
  const envelope = body as { success?: unknown; error?: unknown };
  return envelope.success === false && typeof envelope.error === "string";
}
