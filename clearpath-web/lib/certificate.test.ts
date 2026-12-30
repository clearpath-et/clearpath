import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  canDownloadCertificate,
  certificateFileName,
  certificatePdfPath,
} from "./certificate.ts";

describe("certificate download", () => {
  it("shows the button only for a completed request with a code", () => {
    assert.equal(canDownloadCertificate("COMPLETED", "CP-2026-AB12CD"), true);
    assert.equal(canDownloadCertificate("IN_PROGRESS", "CP-2026-AB12CD"), false);
    assert.equal(canDownloadCertificate("READY_FOR_REGISTRAR", null), false);
    assert.equal(canDownloadCertificate("COMPLETED", null), false);
  });

  it("asks the API for the request certificate PDF", () => {
    assert.equal(certificatePdfPath(12), "/api/certificates/12/pdf");
  });

  it("names the file after the verification code", () => {
    assert.equal(
      certificateFileName("CP-2026-AB12CD", 'attachment; filename="CP-2026-AB12CD.pdf"'),
      "CP-2026-AB12CD.pdf",
    );
    assert.equal(certificateFileName("CP-2026-AB12CD", null), "CP-2026-AB12CD.pdf");
  });
});
