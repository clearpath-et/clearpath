"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { canDownloadCertificate, downloadCertificatePdf } from "@/lib/certificate";

export function CertificateDownload({
  requestId,
  status,
  verificationCode,
}: {
  requestId: number;
  status: string;
  verificationCode: string | null;
}) {
  const [busy, setBusy] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [savedName, setSavedName] = useState<string | null>(null);

  if (!canDownloadCertificate(status, verificationCode) || !verificationCode) {
    return null;
  }

  async function handleDownload() {
    setBusy(true);
    setErrorMessage(null);
    const result = await downloadCertificatePdf(requestId, verificationCode);
    setBusy(false);
    if (result.ok) {
      setSavedName(result.fileName);
      return;
    }
    setSavedName(null);
    setErrorMessage(result.message);
  }

  return (
    <section className="border-t border-line pt-5" aria-label="Clearance certificate">
      <p className="max-w-prose text-sm leading-relaxed text-muted">
        This clearance is finished. Keep the code if someone asks to check it later.
      </p>
      <p className="mt-4 text-[1.65rem] font-semibold tracking-[0.14em] text-ink sm:text-[1.85rem]">
        {verificationCode}
      </p>
      <div className="mt-5">
        <Button
          className="w-full sm:w-auto"
          disabled={busy}
          onClick={() => {
            void handleDownload();
          }}
        >
          {busy ? "Downloading..." : "Download certificate"}
        </Button>
      </div>
      {savedName ? (
        <p className="mt-3 text-sm text-approved" role="status">
          Saved {savedName}. Open it to see the QR code.
        </p>
      ) : null}
      {errorMessage ? (
        <p className="mt-3 text-sm text-rejected" role="alert">
          {errorMessage}
        </p>
      ) : null}
    </section>
  );
}
