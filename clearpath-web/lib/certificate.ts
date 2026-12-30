export type CertificateDownloadOutcome =
  | { ok: true; fileName: string }
  | { ok: false; message: string };

export function canDownloadCertificate(status: string, verificationCode: string | null): boolean {
  return status === "COMPLETED" && Boolean(verificationCode?.trim());
}

export function certificatePdfPath(requestId: number): string {
  return `/api/certificates/${requestId}/pdf`;
}

export function certificateFileName(
  verificationCode: string | null,
  contentDisposition: string | null,
): string {
  const fromHeader = fileNameFromDisposition(contentDisposition);
  if (fromHeader) return fromHeader;
  const code = verificationCode?.trim();
  return code ? `${code}.pdf` : "clearance-certificate.pdf";
}

export async function downloadCertificatePdf(
  requestId: number,
  verificationCode: string | null,
  fetchImpl: typeof fetch = fetch,
): Promise<CertificateDownloadOutcome> {
  try {
    const response = await fetchImpl(certificatePdfPath(requestId), {
      method: "GET",
      credentials: "include",
      cache: "no-store",
      headers: { Accept: "application/pdf" },
    });

    if (!response.ok) {
      return { ok: false, message: await downloadErrorMessage(response) };
    }

    const bytes = new Uint8Array(await response.arrayBuffer());
    if (!startsWithPdf(bytes)) {
      return { ok: false, message: "The certificate file could not be opened. Try again." };
    }

    const fileName = certificateFileName(
      verificationCode,
      response.headers.get("Content-Disposition"),
    );
    savePdf(bytes, fileName);
    return { ok: true, fileName };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}

function startsWithPdf(bytes: Uint8Array): boolean {
  return (
    bytes.length >= 5 &&
    bytes[0] === 0x25 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x44 &&
    bytes[3] === 0x46 &&
    bytes[4] === 0x2d
  );
}

function fileNameFromDisposition(value: string | null): string | null {
  if (!value) return null;
  const match = /filename="([^"]+)"/i.exec(value);
  const name = match?.[1]?.trim();
  return name && name.toLowerCase().endsWith(".pdf") ? name : null;
}

function savePdf(bytes: Uint8Array, fileName: string): void {
  const copy = new Uint8Array(bytes.byteLength);
  copy.set(bytes);
  const blob = new Blob([copy], { type: "application/pdf" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = fileName;
  link.rel = "noopener";
  document.body.append(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

async function downloadErrorMessage(response: Response): Promise<string> {
  try {
    const body: unknown = await response.json();
    if (typeof body === "object" && body !== null) {
      const error = (body as { error?: unknown }).error;
      if (typeof error === "string" && error.trim()) return error.trim();
    }
  } catch {
    // The reply was not JSON.
  }
  if (response.status === 401) return "Sign in to continue.";
  if (response.status === 403) return "You cannot download this certificate.";
  if (response.status === 404) return "That certificate was not found.";
  return "Could not download the certificate. Try again.";
}
