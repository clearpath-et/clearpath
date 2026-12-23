import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { defaultAcademicYear, validateRequestForm } from "./request.ts";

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
