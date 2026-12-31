import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { normalizeVerifyCode, verifyCertificate } from "./verify.ts";

describe("normalizeVerifyCode", () => {
  it("trims and uppercases plain codes and extracts codes from verify URLs", () => {
    assert.equal(normalizeVerifyCode("  cp-2026-ab12cd "), "CP-2026-AB12CD");
    assert.equal(
      normalizeVerifyCode("https://clearpath.local/verify/cp-2026-xy98zw"),
      "CP-2026-XY98ZW",
    );
    assert.equal(normalizeVerifyCode("   "), "");
  });
});

describe("verifyCertificate", () => {
  it("rejects empty input without calling fetch", async () => {
    const outcome = await verifyCertificate("  ");
    assert.equal(outcome.ok, false);
  });

  it("returns valid student name and date for a matching code", async () => {
    const origFetch = globalThis.fetch;
    try {
      globalThis.fetch = async (input) => {
        assert.equal(String(input), "/api/verify/CP-2026-AB12CD");
        return new Response(
          JSON.stringify({
            success: true,
            data: {
              valid: true,
              studentName: "Selam Tesfaye",
              issuedAt: "2026-12-28T10:15:00",
            },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        );
      };

      const outcome = await verifyCertificate("cp-2026-ab12cd");
      assert.equal(outcome.ok, true);
      if (outcome.ok) {
        assert.equal(outcome.code, "CP-2026-AB12CD");
        assert.equal(outcome.result.valid, true);
        if (outcome.result.valid) {
          assert.equal(outcome.result.studentName, "Selam Tesfaye");
          assert.equal(outcome.result.issuedAt, "2026-12-28T10:15:00");
        }
      }
    } finally {
      globalThis.fetch = origFetch;
    }
  });

  it("returns invalid cleanly for unknown or 404 codes without crashing", async () => {
    const origFetch = globalThis.fetch;
    try {
      globalThis.fetch = async () =>
        new Response(
          JSON.stringify({
            success: true,
            data: { valid: false, studentName: null, issuedAt: null },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } },
        );

      const outcome = await verifyCertificate("CP-2026-WRONG1");
      assert.equal(outcome.ok, true);
      if (outcome.ok) {
        assert.equal(outcome.result.valid, false);
      }

      globalThis.fetch = async () => new Response(null, { status: 404 });
      const missingOutcome = await verifyCertificate("CP-2026-NONE");
      assert.equal(missingOutcome.ok, true);
      if (missingOutcome.ok) {
        assert.equal(missingOutcome.result.valid, false);
      }
    } finally {
      globalThis.fetch = origFetch;
    }
  });
});
