import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  checkCertificate,
  looksLikeVerifyCode,
  normalizeVerifyCode,
  verifyPagePath,
  verifyPath,
} from "./verify.ts";

describe("public certificate check", () => {
  it("normalizes a pasted code", () => {
    assert.equal(normalizeVerifyCode("  cp-2026-ab12cd "), "CP-2026-AB12CD");
    assert.equal(looksLikeVerifyCode("CP-2026-AB12CD"), true);
    assert.equal(looksLikeVerifyCode("not-a-code"), false);
  });

  it("builds the public page and API paths", () => {
    assert.equal(verifyPath("cp-2026-ab12cd"), "/api/verify/CP-2026-AB12CD");
    assert.equal(verifyPagePath("CP-2026-AB12CD"), "/verify/CP-2026-AB12CD");
  });

  it("returns invalid without a cookie when the API says the code is not valid", async () => {
    const view = await checkCertificate("CP-2026-ZZZZZZ", async (input, init) => {
      assert.equal(String(input), "/api/verify/CP-2026-ZZZZZZ");
      assert.equal(init?.credentials, "omit");
      return new Response(JSON.stringify({ success: true, data: { valid: false } }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    });
    assert.deepEqual(view, { kind: "invalid", code: "CP-2026-ZZZZZZ" });
  });

  it("returns the student name and issue date for a real code", async () => {
    const view = await checkCertificate("CP-2026-AB12CD", async () => {
      return new Response(
        JSON.stringify({
          success: true,
          data: { valid: true, studentName: "Selam Tesfaye", issuedAt: "2026-12-30T18:00:00" },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    });
    assert.deepEqual(view, {
      kind: "valid",
      code: "CP-2026-AB12CD",
      studentName: "Selam Tesfaye",
      issuedAt: "2026-12-30T18:00:00",
    });
  });
});
