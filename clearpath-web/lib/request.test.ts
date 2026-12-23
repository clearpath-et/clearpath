import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  defaultAcademicYear,
  findActiveRequestForYear,
  findCurrentRequest,
  requestHref,
  requestTypeLabel,
  validateRequestForm,
  type ClearanceRequestView,
} from "./request.ts";

const sampleRequest = (
  overrides: Partial<ClearanceRequestView> = {},
): ClearanceRequestView => ({
  id: 12,
  type: "graduation",
  academicYear: "2026",
  status: "IN_PROGRESS",
  submittedAt: "2026-12-23T10:00:00Z",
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
