import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  canSubmitChangePassword,
  passwordsMatch,
  validateChangePasswordForm,
} from "./password.ts";

describe("change password form", () => {
  it("enables submit only when the two new passwords match", () => {
    assert.equal(
      canSubmitChangePassword({
        currentPassword: "Selam123!",
        newPassword: "NewPass12",
        confirmPassword: "NewPass1",
      }),
      false,
    );
    assert.equal(
      passwordsMatch({ newPassword: "NewPass12", confirmPassword: "NewPass12" }),
      true,
    );
    assert.equal(
      canSubmitChangePassword({
        currentPassword: "Selam123!",
        newPassword: "NewPass12",
        confirmPassword: "NewPass12",
      }),
      true,
    );
  });

  it("explains a mismatch next to the confirm field", () => {
    const result = validateChangePasswordForm({
      currentPassword: "Selam123!",
      newPassword: "NewPass12",
      confirmPassword: "NewPass99",
    });
    assert.equal(result.success, false);
    if (!result.success) {
      assert.equal(result.fieldErrors.confirmPassword, "The new passwords do not match.");
    }
  });

  it("rejects a short new password", () => {
    const result = validateChangePasswordForm({
      currentPassword: "Selam123!",
      newPassword: "short",
      confirmPassword: "short",
    });
    assert.equal(result.success, false);
    if (!result.success) {
      assert.equal(result.fieldErrors.newPassword, "Password must be at least 8 characters.");
    }
  });
});
