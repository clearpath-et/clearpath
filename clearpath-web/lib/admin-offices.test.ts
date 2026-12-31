import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { officeTypeLabel } from "./admin-offices.ts";

describe("admin offices", () => {
  it("writes office types in plain language", () => {
    assert.equal(officeTypeLabel("LIBRARY"), "Library");
    assert.equal(officeTypeLabel("DEPARTMENT"), "Department");
    assert.equal(officeTypeLabel("REGISTRAR"), "Registrar");
  });
});
