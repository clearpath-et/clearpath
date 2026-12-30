import assert from "node:assert/strict";
import { describe, it } from "node:test";
import type { ClearanceRequestView } from "./request";
import {
  applyRecheckToRequest,
  canRequestRecheck,
  readRecheckResponse,
  requestStepRecheck,
  type RecheckedStep,
} from "./step-recheck.ts";

const sampleRequest = (): ClearanceRequestView => ({
  id: 1,
  type: "graduation",
  academicYear: "2026",
  status: "IN_PROGRESS",
  submittedAt: "2026-12-25T09:00:00",
  verificationCode: null,
  steps: [
    {
      id: 10,
      officeName: "Library",
      officeType: "LIBRARY",
      status: "REJECTED",
      comment: "1 unreturned book",
      decidedAt: "2026-12-26T10:00:00",
      reviewerName: "Yonas Alemu",
    },
    {
      id: 11,
      officeName: "Dormitory",
      officeType: "DORMITORY",
      status: "APPROVED",
      comment: "Key returned",
      decidedAt: "2026-12-26T09:30:00",
      reviewerName: "Marta Desta",
    },
  ],
});

const pendingRecheck: RecheckedStep = {
  requestId: 1,
  requestStatus: "IN_PROGRESS",
  stepId: 10,
  status: "PENDING",
  comment: null,
  decidedAt: null,
  reviewerName: null,
};

describe("canRequestRecheck", () => {
  it("shows the button only for REJECTED steps on active requests", () => {
    assert.equal(canRequestRecheck("IN_PROGRESS", "REJECTED"), true);
    assert.equal(canRequestRecheck("SUBMITTED", "REJECTED"), true);
    assert.equal(canRequestRecheck("READY_FOR_REGISTRAR", "REJECTED"), true);
  });

  it("hides the button for approved, pending, completed, or cancelled steps", () => {
    assert.equal(canRequestRecheck("IN_PROGRESS", "APPROVED"), false);
    assert.equal(canRequestRecheck("IN_PROGRESS", "PENDING"), false);
    assert.equal(canRequestRecheck("COMPLETED", "REJECTED"), false);
    assert.equal(canRequestRecheck("CANCELLED", "REJECTED"), false);
  });
});

describe("applyRecheckToRequest", () => {
  it("returns only the rejected step to PENDING without changing other offices", () => {
    const updated = applyRecheckToRequest(sampleRequest(), pendingRecheck);

    assert.equal(updated.steps[0]?.status, "PENDING");
    assert.equal(updated.steps[0]?.comment, null);
    assert.equal(updated.steps[0]?.reviewerName, null);
    assert.equal(updated.steps[0]?.decidedAt, null);

    assert.equal(updated.steps[1]?.status, "APPROVED");
    assert.equal(updated.steps[1]?.comment, "Key returned");
    assert.equal(updated.steps[1]?.reviewerName, "Marta Desta");
  });
});

describe("requestStepRecheck", () => {
  it("posts to /api/steps/{id}/recheck and parses the PENDING step", async () => {
    let capturedUrl = "";
    let capturedMethod = "";
    const mockFetch: typeof fetch = async (input, init) => {
      capturedUrl = String(input);
      capturedMethod = String(init?.method ?? "");
      return new Response(
        JSON.stringify({
          success: true,
          data: {
            requestId: 1,
            requestStatus: "IN_PROGRESS",
            step: {
              id: 10,
              officeId: 1,
              officeName: "Library",
              officeType: "LIBRARY",
              status: "PENDING",
              comment: null,
              reviewer: null,
              decidedAt: null,
            },
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    };

    const result = await requestStepRecheck(10, mockFetch);

    assert.equal(capturedUrl, "/api/steps/10/recheck");
    assert.equal(capturedMethod, "POST");
    assert.equal(result.ok, true);
    if (result.ok) {
      assert.equal(result.recheck.status, "PENDING");
      assert.equal(result.recheck.comment, null);
      assert.equal(result.recheck.reviewerName, null);
    }
  });

  it("maps 403 and 409 responses cleanly", async () => {
    const forbiddenFetch: typeof fetch = async () =>
      new Response(JSON.stringify({ success: false }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    const forbidden = await requestStepRecheck(10, forbiddenFetch);
    assert.equal(forbidden.ok, false);
    if (!forbidden.ok) {
      assert.equal(forbidden.status, 403);
      assert.equal(
        forbidden.message,
        "You can only request a re-check on your own clearance request.",
      );
    }

    const conflictFetch: typeof fetch = async () =>
      new Response(
        JSON.stringify({
          success: false,
          error: "Only a rejected step can be sent for a re-check.",
        }),
        { status: 409, headers: { "Content-Type": "application/json" } },
      );
    const conflict = await requestStepRecheck(10, conflictFetch);
    assert.equal(conflict.ok, false);
    if (!conflict.ok) {
      assert.equal(conflict.status, 409);
      assert.equal(conflict.message, "Only a rejected step can be sent for a re-check.");
    }
  });

  it("rejects malformed envelopes", () => {
    assert.equal(readRecheckResponse({ success: false }), null);
    assert.equal(readRecheckResponse({ success: true, data: {} }), null);
  });
});
