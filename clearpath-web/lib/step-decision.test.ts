import assert from "node:assert/strict";
import { describe, it } from "node:test";
import type { OfficeQueueEntry } from "./office-queue.ts";
import {
  MAX_DECISION_NOTE_LENGTH,
  NOTE_TOO_LONG,
  REJECT_REASON_REQUIRED,
  applyDecisionToQueue,
  canSubmitDecision,
  readDecisionResponse,
  submitStepDecision,
  validateDecisionNote,
  type StepDecisionPayload,
} from "./step-decision.ts";

const sampleEntry = (overrides: Partial<OfficeQueueEntry> = {}): OfficeQueueEntry => ({
  stepId: 10,
  requestId: 1,
  studentName: "Selam Tesfaye",
  universityId: "UGR/1001/16",
  departmentName: "Computer Science",
  officeName: "Library",
  officeType: "LIBRARY",
  requestType: "graduation",
  academicYear: "2026",
  status: "PENDING",
  comment: null,
  submittedAt: "2026-12-25T09:00:00",
  ...overrides,
});

const approvedPayload: StepDecisionPayload = {
  requestId: 1,
  requestStatus: "IN_PROGRESS",
  stepId: 10,
  status: "APPROVED",
  comment: "Books returned",
};

describe("validateDecisionNote and canSubmitDecision", () => {
  it("allows an empty note when approving", () => {
    const result = validateDecisionNote("approve", "   ");
    assert.deepEqual(result, { ok: true, value: null });
    assert.equal(canSubmitDecision("approve", "   ", false), true);
  });

  it("blocks rejecting with an empty or whitespace reason", () => {
    assert.deepEqual(validateDecisionNote("reject", ""), {
      ok: false,
      message: REJECT_REASON_REQUIRED,
    });
    assert.deepEqual(validateDecisionNote("reject", "   \n\t "), {
      ok: false,
      message: REJECT_REASON_REQUIRED,
    });
    assert.equal(canSubmitDecision("reject", "", false), false);
    assert.equal(canSubmitDecision("reject", "   ", false), false);
  });

  it("blocks notes over 500 characters and disables submit while saving", () => {
    const tooLong = "x".repeat(MAX_DECISION_NOTE_LENGTH + 1);
    assert.deepEqual(validateDecisionNote("approve", tooLong), {
      ok: false,
      message: NOTE_TOO_LONG,
    });
    assert.equal(canSubmitDecision("reject", "Unreturned book", false), true);
    assert.equal(canSubmitDecision("reject", "Unreturned book", true), false);
  });
});

describe("submitStepDecision", () => {
  it("does not call the API when rejecting with a blank reason", async () => {
    let called = false;
    const mockFetch: typeof fetch = async () => {
      called = true;
      throw new Error("Should not be called");
    };

    const result = await submitStepDecision(10, "reject", "   ", mockFetch);

    assert.equal(called, false);
    assert.equal(result.ok, false);
    if (!result.ok) {
      assert.equal(result.message, REJECT_REASON_REQUIRED);
    }
  });

  it("posts empty JSON when approving without a note and reads the response", async () => {
    let capturedUrl = "";
    let capturedBody = "";
    const mockFetch: typeof fetch = async (input, init) => {
      capturedUrl = String(input);
      capturedBody = String(init?.body ?? "");
      return new Response(
        JSON.stringify({
          success: true,
          data: {
            requestId: 1,
            requestStatus: "READY_FOR_REGISTRAR",
            step: {
              id: 10,
              officeId: 1,
              officeName: "Library",
              officeType: "LIBRARY",
              status: "APPROVED",
              comment: null,
              reviewer: { id: 2, name: "Yonas Alemu" },
              decidedAt: "2026-12-26T10:00:00",
            },
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    };

    const result = await submitStepDecision(10, "approve", "  ", mockFetch);

    assert.equal(capturedUrl, "/api/steps/10/approve");
    assert.equal(capturedBody, "{}");
    assert.equal(result.ok, true);
    if (result.ok) {
      assert.equal(result.decision.status, "APPROVED");
      assert.equal(result.decision.requestStatus, "READY_FOR_REGISTRAR");
      assert.equal(result.decision.comment, null);
    }
  });

  it("trims the reject reason and maps 403 errors cleanly", async () => {
    let capturedBody = "";
    const mockFetch: typeof fetch = async (_input, init) => {
      capturedBody = String(init?.body ?? "");
      return new Response(
        JSON.stringify({ success: false, error: "You cannot access clearance steps for another office." }),
        { status: 403, headers: { "Content-Type": "application/json" } },
      );
    };

    const result = await submitStepDecision(10, "reject", "  Missing receipt  ", mockFetch);

    assert.equal(capturedBody, JSON.stringify({ reason: "Missing receipt" }));
    assert.equal(result.ok, false);
    if (!result.ok) {
      assert.equal(result.status, 403);
      assert.equal(result.message, "You cannot access clearance steps for another office.");
    }
  });
});

describe("applyDecisionToQueue and readDecisionResponse", () => {
  it("removes the decided row from the PENDING queue", () => {
    const entries = [sampleEntry({ stepId: 10 }), sampleEntry({ stepId: 11, studentName: "Abel Kebede" })];
    const next = applyDecisionToQueue(entries, "PENDING", approvedPayload);

    assert.deepEqual(
      next.map((item) => item.stepId),
      [11],
    );
  });

  it("updates the row in place when viewing ALL statuses", () => {
    const entries = [sampleEntry({ stepId: 10 }), sampleEntry({ stepId: 11 })];
    const next = applyDecisionToQueue(entries, "ALL", approvedPayload);

    assert.equal(next.length, 2);
    assert.equal(next[0]?.status, "APPROVED");
    assert.equal(next[0]?.comment, "Books returned");
  });

  it("returns null for malformed envelopes", () => {
    assert.equal(readDecisionResponse({ success: false }), null);
    assert.equal(readDecisionResponse({ success: true, data: {} }), null);
  });
});
