import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { officeTypeFromName, officeTypeLabel } from "./admin-offices.ts";

describe("admin offices", () => {
  it("writes office types in plain language", () => {
    assert.equal(officeTypeLabel("LIBRARY"), "Library");
    assert.equal(officeTypeLabel("DEPARTMENT"), "Department");
    assert.equal(officeTypeLabel("REGISTRAR"), "Registrar");
    assert.equal(officeTypeLabel("FINANCE"), "Finance");
  });

  it("builds a type from the office name", () => {
    assert.equal(officeTypeFromName("Finance"), "FINANCE");
    assert.equal(officeTypeFromName("Sports Office"), "SPORTS_OFFICE");
  });
});
