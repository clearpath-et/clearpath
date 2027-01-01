import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { friendlyApiMessage } from "./user-message.ts";

describe("friendlyApiMessage", () => {
  it("keeps a short API sentence", () => {
    assert.equal(
      friendlyApiMessage("Could not load the office queue. Try again.", "Fallback."),
      "Could not load the office queue. Try again.",
    );
  });

  it("hides a Java stack trace", () => {
    assert.equal(
      friendlyApiMessage(
        "java.lang.NullPointerException\n\tat et.clearpath.servlet.OfficeQueueServlet.doGet(OfficeQueueServlet.java:42)",
        "Could not load this page. Try again.",
      ),
      "Could not load this page. Try again.",
    );
  });

  it("hides HTML error pages and empty values", () => {
    assert.equal(
      friendlyApiMessage("<html><body>Internal Server Error</body></html>", "Try again."),
      "Try again.",
    );
    assert.equal(friendlyApiMessage("   ", "Try again."), "Try again.");
    assert.equal(friendlyApiMessage(null, "Try again."), "Try again.");
  });
});
