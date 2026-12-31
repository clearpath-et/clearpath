import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  decidedQueueEntries,
  loadOfficeHistory,
  officeHistoryPath,
} from "./office-history.ts";

describe("office history", () => {
  it("asks the signed-in history API for one request", () => {
    assert.equal(officeHistoryPath(12), "/api/office/history?requestId=12");
  });

  it("keeps only earlier approved and rejected steps", () => {
    assert.deepEqual(
      decidedQueueEntries([
        { requestId: 1, status: "PENDING" },
        { requestId: 2, status: "APPROVED" },
        { requestId: 3, status: "REJECTED" },
      ]).map((entry) => entry.requestId),
      [2, 3],
    );
  });

  it("reads the student and this office's earlier decisions", async () => {
    const result = await loadOfficeHistory(12, async (input) => {
      assert.equal(String(input), "/api/office/history?requestId=12");
      return Response.json({
        success: true,
        data: {
          studentName: "Selam Tesfaye",
          universityId: "UGR/1001/16",
          officeName: "Library",
          decisions: [
            {
              requestId: 12,
              academicYear: "2026",
              requestType: "graduation",
              status: "REJECTED",
              comment: "Unreturned item",
              decidedAt: "2026-12-30T18:00:00",
              reviewerName: "Yonas Alemu",
            },
          ],
        },
      });
    });

    assert.equal(result.ok, true);
    if (!result.ok) return;
    assert.equal(result.history.studentName, "Selam Tesfaye");
    assert.equal(result.history.decisions[0]?.comment, "Unreturned item");
  });
});
