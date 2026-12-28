import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  FINALIZE_NOTE_TOO_LONG,
  MAX_FINALIZE_NOTE_LENGTH,
  applyFinalizeToQueue,
  finalizeClearanceRequest,
  loadRegistrarRequests,
  readFinalizeResult,
  validateFinalizeNote,
  type FinalizeResult,
  type RegistrarQueueItem,
} from "./registrar.ts";

const sampleItem = (overrides: Partial<RegistrarQueueItem> = {}): RegistrarQueueItem => ({
  requestId: 10,
  studentName: "Selam Tesfaye",
  universityId: "UGR/1001/16",
  departmentName: "Computer Science",
  requestType: "graduation",
  academicYear: "2026",
  status: "READY_FOR_REGISTRAR",
  submittedAt: "2026-12-23T12:00:00",
  completedAt: null,
  approvedSteps: 4,
  totalSteps: 4,
  verificationCode: null,
  issuedAt: null,
  ...overrides,
});

const sampleFinalize: FinalizeResult = {
  requestId: 10,
  status: "COMPLETED",
  completedAt: "2026-12-28T17:45:00",
  verificationCode: "CP-2026-AB12CD",
  issuedAt: "2026-12-28T17:45:00",
};

describe("validateFinalizeNote", () => {
  it("treats blank notes as null and blocks over-length notes", () => {
    assert.deepEqual(validateFinalizeNote("   "), { ok: true, value: null });
    assert.deepEqual(validateFinalizeNote("  All cleared  "), { ok: true, value: "All cleared" });
    assert.deepEqual(validateFinalizeNote("x".repeat(MAX_FINALIZE_NOTE_LENGTH + 1)), {
      ok: false,
      message: FINALIZE_NOTE_TOO_LONG,
    });
  });
});

describe("loadRegistrarRequests", () => {
  it("loads ready requests from GET /api/registrar/requests", async () => {
    let capturedUrl = "";
    const mockFetch: typeof fetch = async (input) => {
      capturedUrl = String(input);
      return new Response(
        JSON.stringify({ success: true, data: [sampleItem()] }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    };

    const result = await loadRegistrarRequests("Selam", "READY_FOR_REGISTRAR", mockFetch);

    assert.equal(capturedUrl, "/api/registrar/requests?search=Selam&status=READY_FOR_REGISTRAR");
    assert.equal(result.ok, true);
    if (result.ok) {
      assert.equal(result.entries.length, 1);
      assert.equal(result.entries[0]?.studentName, "Selam Tesfaye");
    }
  });

  it("maps 403 errors to a clear registrar permission message", async () => {
    const mockFetch: typeof fetch = async () =>
      new Response(JSON.stringify({ success: false }), { status: 403 });

    const result = await loadRegistrarRequests("", "READY_FOR_REGISTRAR", mockFetch);

    assert.equal(result.ok, false);
    if (!result.ok) {
      assert.equal(result.message, "Only the registrar can view this queue.");
    }
  });
});

describe("finalizeClearanceRequest and applyFinalizeToQueue", () => {
  it("posts optional note and parses the issued verification code", async () => {
    let capturedUrl = "";
    let capturedBody = "";
    const mockFetch: typeof fetch = async (input, init) => {
      capturedUrl = String(input);
      capturedBody = String(init?.body ?? "");
      return new Response(
        JSON.stringify({ success: true, data: sampleFinalize }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    };

    const outcome = await finalizeClearanceRequest(10, "  Cleared  ", mockFetch);

    assert.equal(capturedUrl, "/api/requests/10/finalize");
    assert.equal(capturedBody, JSON.stringify({ note: "Cleared" }));
    assert.equal(outcome.ok, true);
    if (outcome.ok) {
      assert.equal(outcome.result.verificationCode, "CP-2026-AB12CD");
    }
  });

  it("removes finalized items from READY_FOR_REGISTRAR and updates ALL view", () => {
    const items = [sampleItem({ requestId: 10 }), sampleItem({ requestId: 11, studentName: "Abel" })];

    const readyNext = applyFinalizeToQueue(items, "READY_FOR_REGISTRAR", sampleFinalize);
    assert.deepEqual(
      readyNext.map((item) => item.requestId),
      [11],
    );

    const allNext = applyFinalizeToQueue(items, "ALL", sampleFinalize);
    assert.equal(allNext[0]?.status, "COMPLETED");
    assert.equal(allNext[0]?.verificationCode, "CP-2026-AB12CD");
  });

  it("returns null on malformed finalize payloads", () => {
    assert.equal(readFinalizeResult({ success: false }), null);
    assert.equal(readFinalizeResult({ success: true, data: { requestId: 10 } }), null);
  });
});
