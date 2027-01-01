import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { canCancelRequest } from "./cancel-rules.ts";
import type { ClearanceRequestView, ClearanceStepView } from "./request.ts";

const step = (status: string, id = 1): ClearanceStepView => ({
  id,
  officeName: "Library",
  officeType: "LIBRARY",
  status,
  comment: null,
  decidedAt: null,
  reviewerName: null,
});

const request = (overrides: Partial<ClearanceRequestView> = {}): ClearanceRequestView => ({
  id: 12,
  type: "graduation",
  academicYear: "2026",
  status: "IN_PROGRESS",
  submittedAt: "2026-12-23T10:00:00Z",
  verificationCode: null,
  steps: [step("PENDING"), step("PENDING", 2)],
  ...overrides,
});

describe("canCancelRequest", () => {
  it("shows Cancel only while every step is pending", () => {
    assert.equal(canCancelRequest(request()), true);
    assert.equal(canCancelRequest(request({ status: "SUBMITTED" })), true);
  });

  it("hides Cancel after the first approval or when the request is closed", () => {
    assert.equal(
      canCancelRequest(request({ steps: [step("APPROVED"), step("PENDING", 2)] })),
      false,
    );
    assert.equal(canCancelRequest(request({ status: "CANCELLED" })), false);
    assert.equal(canCancelRequest(request({ status: "COMPLETED" })), false);
    assert.equal(canCancelRequest(request({ steps: [] })), false);
  });
});
