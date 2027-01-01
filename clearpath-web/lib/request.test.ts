import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  defaultAcademicYear,
  findActiveRequestForYear,
  findCurrentRequest,
  readClearanceRequest,
  requestHref,
  requestTypeLabel,
  stepCommentText,
  trackerHeadline,
  validateRequestForm,
  type ClearanceRequestView,
  type ClearanceStepView,
} from "./request.ts";

const sampleStep = (overrides: Partial<ClearanceStepView> = {}): ClearanceStepView => ({
  id: 1,
  officeName: "Library",
  officeType: "LIBRARY",
  status: "PENDING",
  comment: null,
  decidedAt: null,
  reviewerName: null,
  ...overrides,
});

const sampleRequest = (
  overrides: Partial<ClearanceRequestView> = {},
): ClearanceRequestView => ({
  id: 12,
  type: "graduation",
  academicYear: "2026",
  status: "IN_PROGRESS",
  submittedAt: "2026-12-23T10:00:00Z",
  verificationCode: null,
  steps: [],
  ...overrides,
});

describe("validateRequestForm", () => {
  it("accepts a graduation request for a four-digit year", () => {
    const result = validateRequestForm({ type: "graduation", academicYear: "2026" });
    assert.equal(result.success, true);
    if (result.success) {
      assert.equal(result.data.type, "graduation");
      assert.equal(result.data.academicYear, "2026");
    }
  });

  it("asks for a type and a year before the API is called", () => {
    const result = validateRequestForm({ type: "", academicYear: "" });
    assert.equal(result.success, false);
    if (!result.success) {
      assert.equal(result.fieldErrors.type, "Choose semester-end, graduation, or withdrawal.");
      assert.equal(result.fieldErrors.academicYear, "Enter the academic year as four digits, like 2026.");
    }
  });
});

describe("defaultAcademicYear", () => {
  it("uses the current calendar year", () => {
    assert.equal(defaultAcademicYear(new Date("2026-12-23T00:00:00Z")), "2026");
  });
});

describe("request links", () => {
  it("opens a student request by id", () => {
    assert.equal(requestHref(12), "/student/requests/12");
  });

  it("labels known request types", () => {
    assert.equal(requestTypeLabel("semester-end"), "Semester end");
    assert.equal(requestTypeLabel("graduation"), "Graduation");
  });
});

describe("active requests", () => {
  it("finds the open request for the same academic year", () => {
    const found = findActiveRequestForYear(
      [
        sampleRequest({ id: 4, academicYear: "2025", status: "COMPLETED" }),
        sampleRequest({ id: 9, academicYear: "2026", status: "IN_PROGRESS" }),
      ],
      "2026",
    );
    assert.equal(found?.id, 9);
  });

  it("ignores a completed request from that year", () => {
    const found = findActiveRequestForYear(
      [sampleRequest({ status: "COMPLETED" })],
      "2026",
    );
    assert.equal(found, null);
  });

  it("prefers the active request on the student home", () => {
    const current = findCurrentRequest([
      sampleRequest({ id: 20, status: "COMPLETED", academicYear: "2025" }),
      sampleRequest({ id: 18, status: "IN_PROGRESS" }),
    ]);
    assert.equal(current?.id, 18);
  });
});

describe("tracker copy", () => {
  it("says a cancelled request was cancelled", () => {
    assert.equal(
      trackerHeadline(
        sampleRequest({
          status: "CANCELLED",
          steps: [sampleStep({ officeName: "Library", status: "PENDING" })],
        }),
      ),
      "This request was cancelled.",
    );
  });

  it("names the office that is still waiting", () => {
    assert.equal(
      trackerHeadline(
        sampleRequest({
          steps: [
            sampleStep({ officeName: "Library", status: "APPROVED" }),
            sampleStep({ id: 2, officeName: "Dormitory", status: "PENDING" }),
          ],
        }),
      ),
      "Waiting on Dormitory.",
    );
  });

  it("names the office that is blocking the student", () => {
    assert.equal(
      trackerHeadline(
        sampleRequest({
          steps: [sampleStep({ officeName: "Library", status: "REJECTED", comment: "Fine unpaid" })],
        }),
      ),
      "Library is blocking this request.",
    );
  });

  it("shows the rejection reason when the office wrote one", () => {
    assert.equal(
      stepCommentText(sampleStep({ status: "REJECTED", comment: "Return the library book." })),
      "Return the library book.",
    );
  });
});

describe("readClearanceRequest", () => {
  it("keeps the step comment, date, and reviewer from the request reply", () => {
    const request = readClearanceRequest({
      id: 8,
      type: "graduation",
      academicYear: "2026",
      status: "IN_PROGRESS",
      submittedAt: "2026-12-24T02:18:58",
      steps: [
        {
          id: 25,
          officeName: "Library",
          officeType: "LIBRARY",
          status: "REJECTED",
          comment: "Return the library book.",
          decidedAt: "2026-12-24T09:00:00",
          reviewer: { id: 2, name: "Liya Bekele" },
        },
      ],
    });

    assert.equal(request?.steps[0]?.comment, "Return the library book.");
    assert.equal(request?.steps[0]?.decidedAt, "2026-12-24T09:00:00");
    assert.equal(request?.steps[0]?.reviewerName, "Liya Bekele");
  });

  it("still reads an older cached request that has no comment fields", () => {
    const request = readClearanceRequest({
      id: 8,
      type: "graduation",
      academicYear: "2026",
      status: "IN_PROGRESS",
      submittedAt: "2026-12-24T02:18:58",
      steps: [
        {
          id: 25,
          officeName: "Library",
          officeType: "LIBRARY",
          status: "PENDING",
        },
      ],
    });

    assert.equal(request?.steps[0]?.comment, null);
    assert.equal(request?.steps[0]?.decidedAt, null);
    assert.equal(request?.verificationCode, null);
  });

  it("keeps the verification code on a completed request", () => {
    const request = readClearanceRequest({
      id: 8,
      type: "graduation",
      academicYear: "2026",
      status: "COMPLETED",
      submittedAt: "2026-12-24T02:18:58",
      verificationCode: "CP-2026-AB12CD",
      steps: [],
    });

    assert.equal(request?.verificationCode, "CP-2026-AB12CD");
  });
});
