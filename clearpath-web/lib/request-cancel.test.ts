import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { canCancelRequest, cancelClearanceRequest } from "./request.ts";

describe("canCancelRequest", () => {
  it("shows cancel only when all steps are pending on an active request", () => {
    assert.equal(
      canCancelRequest({
        status: "SUBMITTED",
        steps: [
          {
            id: 1,
            officeName: "Library",
            officeType: "LIBRARY",
            status: "PENDING",
            comment: null,
            decidedAt: null,
            reviewerName: null,
          },
          {
            id: 2,
            officeName: "Dormitory",
            officeType: "DORMITORY",
            status: "PENDING",
            comment: null,
            decidedAt: null,
            reviewerName: null,
          },
        ],
      }),
      true,
    );
  });

  it("hides cancel after the first approval, rejection, or cancellation", () => {
    assert.equal(
      canCancelRequest({
        status: "IN_PROGRESS",
        steps: [
          {
            id: 1,
            officeName: "Library",
            officeType: "LIBRARY",
            status: "APPROVED",
            comment: null,
            decidedAt: "2026-06-01T10:00:00Z",
            reviewerName: "Staff",
          },
          {
            id: 2,
            officeName: "Dormitory",
            officeType: "DORMITORY",
            status: "PENDING",
            comment: null,
            decidedAt: null,
            reviewerName: null,
          },
        ],
      }),
      false,
    );

    assert.equal(
      canCancelRequest({
        status: "CANCELLED",
        steps: [
          {
            id: 1,
            officeName: "Library",
            officeType: "LIBRARY",
            status: "PENDING",
            comment: null,
            decidedAt: null,
            reviewerName: null,
          },
        ],
      }),
      false,
    );
  });
});

describe("cancelClearanceRequest", () => {
  it("posts to /api/requests/{id}/cancel and parses the cancelled request", async () => {
    let calledUrl = "";
    let calledMethod = "";
    const fakeFetch: typeof fetch = async (input, init) => {
      calledUrl = String(input);
      calledMethod = init?.method ?? "";
      return new Response(
        JSON.stringify({
          success: true,
          data: {
            id: 14,
            type: "graduation",
            academicYear: "2026",
            status: "CANCELLED",
            submittedAt: "2026-06-01T08:00:00Z",
            verificationCode: null,
            steps: [
              {
                id: 1,
                officeName: "Library",
                officeType: "LIBRARY",
                status: "PENDING",
                comment: null,
                decidedAt: null,
                reviewerName: null,
              },
            ],
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    };

    const result = await cancelClearanceRequest(14, fakeFetch);
    assert.equal(calledUrl, "/api/requests/14/cancel");
    assert.equal(calledMethod, "POST");
    assert.equal(result.ok, true);
    if (result.ok) {
      assert.equal(result.request.status, "CANCELLED");
    }
  });

  it("maps 409 conflicts cleanly", async () => {
    const fakeFetch: typeof fetch = async () =>
      new Response(
        JSON.stringify({
          success: false,
          error: "You can cancel only while every office step is still pending.",
        }),
        { status: 409, headers: { "Content-Type": "application/json" } },
      );

    const result = await cancelClearanceRequest(14, fakeFetch);
    assert.equal(result.ok, false);
    if (!result.ok) {
      assert.equal(result.status, 409);
      assert.equal(
        result.message,
        "You can cancel only while every office step is still pending.",
      );
    }
  });
});
