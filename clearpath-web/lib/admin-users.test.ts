import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  createUserPayload,
  officesForRole,
  validateAdminUserForm,
  type AdminOffice,
  type AdminUserFormValues,
} from "./admin-users.ts";

const OFFICES: AdminOffice[] = [
  { id: 1, name: "Library", type: "LIBRARY" },
  { id: 2, name: "Dormitory", type: "DORMITORY" },
  { id: 3, name: "Cafeteria", type: "CAFETERIA" },
  { id: 4, name: "Department", type: "DEPARTMENT" },
  { id: 5, name: "Registrar", type: "REGISTRAR" },
  { id: 6, name: "Finance", type: "FINANCE" },
];

const STAFF: AdminUserFormValues = {
  universityId: "LIB/0099",
  fullName: "Marta Library",
  email: "marta.library@clearpath.test",
  phone: "+251 911223344",
  password: "Library123!",
  role: "OFFICE_STAFF",
  departmentId: "",
  officeId: "1",
};

describe("admin users form", () => {
  it("lists office names from the API for the chosen role", () => {
    assert.deepEqual(
      officesForRole("OFFICE_STAFF", OFFICES).map((office) => office.name),
      ["Library", "Dormitory", "Cafeteria", "Finance"],
    );
    assert.deepEqual(
      officesForRole("REGISTRAR", OFFICES).map((office) => office.name),
      ["Registrar"],
    );
  });

  it("accepts a library staff account tied to the Library office", () => {
    assert.deepEqual(validateAdminUserForm(STAFF), { success: true });
    assert.deepEqual(createUserPayload(STAFF), {
      universityId: "LIB/0099",
      fullName: "Marta Library",
      email: "marta.library@clearpath.test",
      phone: "+251 911223344",
      password: "Library123!",
      role: "OFFICE_STAFF",
      departmentId: null,
      officeId: 1,
    });
  });

  it("asks for an office when creating office staff", () => {
    const result = validateAdminUserForm({ ...STAFF, officeId: "" });
    assert.equal(result.success, false);
    if (!result.success) {
      assert.equal(result.fieldErrors.officeId, "Select an office from the list.");
    }
  });
});
