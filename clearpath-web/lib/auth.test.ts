import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  guardDecision,
  homeForRole,
  isProtectedPath,
  pathAllowedForRole,
} from "./auth.ts";

describe("homeForRole", () => {
  it("sends each role to its own home", () => {
    assert.equal(homeForRole("STUDENT"), "/student");
    assert.equal(homeForRole("OFFICE_STAFF"), "/office");
    assert.equal(homeForRole("DEPARTMENT_HEAD"), "/department");
    assert.equal(homeForRole("REGISTRAR"), "/registrar");
    assert.equal(homeForRole("ADMIN"), "/admin");
  });

  it("sends an unknown role to login", () => {
    assert.equal(homeForRole("GUEST"), "/login");
    assert.equal(homeForRole(null), "/login");
  });
});

describe("pathAllowedForRole", () => {
  it("keeps a student on student routes", () => {
    assert.equal(pathAllowedForRole("STUDENT", "/student"), true);
    assert.equal(pathAllowedForRole("STUDENT", "/student/new"), true);
    assert.equal(pathAllowedForRole("STUDENT", "/student/requests"), true);
    assert.equal(pathAllowedForRole("STUDENT", "/student/requests/12"), true);
    assert.equal(pathAllowedForRole("STUDENT", "/admin"), false);
    assert.equal(pathAllowedForRole("STUDENT", "/admin/reports"), false);
    assert.equal(pathAllowedForRole("STUDENT", "/office"), false);
    assert.equal(pathAllowedForRole("STUDENT", "/department"), false);
    assert.equal(pathAllowedForRole("STUDENT", "/registrar"), false);
  });

  it("lets department heads use the office queue and their own home", () => {
    assert.equal(pathAllowedForRole("DEPARTMENT_HEAD", "/department"), true);
    assert.equal(pathAllowedForRole("DEPARTMENT_HEAD", "/office"), true);
    assert.equal(pathAllowedForRole("OFFICE_STAFF", "/office"), true);
    assert.equal(pathAllowedForRole("OFFICE_STAFF", "/department"), false);
  });

  it("keeps registrar and admin on their own routes", () => {
    assert.equal(pathAllowedForRole("REGISTRAR", "/registrar"), true);
    assert.equal(pathAllowedForRole("REGISTRAR", "/admin"), false);
    assert.equal(pathAllowedForRole("ADMIN", "/admin/reports"), true);
    assert.equal(pathAllowedForRole("ADMIN", "/student"), false);
  });

  it("leaves public pages open", () => {
    assert.equal(isProtectedPath("/login"), false);
    assert.equal(pathAllowedForRole("STUDENT", "/login"), true);
    assert.equal(isProtectedPath("/verify"), false);
    assert.equal(isProtectedPath("/verify/CP-2026-AB12CD"), false);
    assert.equal(pathAllowedForRole("STUDENT", "/verify/CP-2026-AB12CD"), true);
  });

  it("lets every signed-in role open the account page", () => {
    assert.equal(isProtectedPath("/account"), true);
    assert.equal(pathAllowedForRole("STUDENT", "/account"), true);
    assert.equal(pathAllowedForRole("OFFICE_STAFF", "/account"), true);
    assert.equal(pathAllowedForRole("DEPARTMENT_HEAD", "/account"), true);
    assert.equal(pathAllowedForRole("REGISTRAR", "/account"), true);
    assert.equal(pathAllowedForRole("ADMIN", "/account"), true);
  });
});

describe("guardDecision", () => {
  const student = { id: 7, name: "Selam Tesfaye", role: "STUDENT" as const };

  it("waits while the session is loading", () => {
    assert.deepEqual(guardDecision("loading", null, "/admin"), { type: "wait" });
  });

  it("sends a signed-out visitor to login", () => {
    assert.deepEqual(guardDecision("unauthenticated", null, "/student"), {
      type: "redirect",
      href: "/login",
    });
  });

  it("sends a student away from an admin URL", () => {
    assert.deepEqual(guardDecision("authenticated", student, "/admin/reports"), {
      type: "redirect",
      href: "/student",
    });
  });

  it("sends other roles back to their own home", () => {
    const staff = { id: 2, name: "Yonas Alemu", role: "OFFICE_STAFF" as const };
    const head = { id: 5, name: "Rahel Girma", role: "DEPARTMENT_HEAD" as const };
    const registrar = { id: 6, name: "Samuel Abebe", role: "REGISTRAR" as const };
    const admin = { id: 1, name: "Hanna Bekele", role: "ADMIN" as const };
    assert.deepEqual(guardDecision("authenticated", staff, "/student"), {
      type: "redirect",
      href: "/office",
    });
    assert.deepEqual(guardDecision("authenticated", head, "/admin"), {
      type: "redirect",
      href: "/department",
    });
    assert.deepEqual(guardDecision("authenticated", registrar, "/office"), {
      type: "redirect",
      href: "/registrar",
    });
    assert.deepEqual(guardDecision("authenticated", admin, "/student"), {
      type: "redirect",
      href: "/admin",
    });
    assert.deepEqual(guardDecision("authenticated", head, "/office"), { type: "allow" });
  });

  it("allows a student on the student home", () => {
    assert.deepEqual(guardDecision("authenticated", student, "/student"), { type: "allow" });
  });

  it("shows an error instead of looping when the session check fails", () => {
    assert.deepEqual(guardDecision("error", null, "/office"), { type: "error" });
  });
});
