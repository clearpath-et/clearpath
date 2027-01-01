import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  queuePageCount,
  readOfficeQueuePage,
  type OfficeQueueEntry,
} from "./office-queue.ts";

const entry = (stepId: number): OfficeQueueEntry => ({
  stepId,
  requestId: 10,
  studentName: "Selam Tesfaye",
  universityId: "UGR/1001/16",
  departmentName: "Computer Science",
  officeName: "Library",
  officeType: "LIBRARY",
  requestType: "graduation",
  academicYear: "2026",
  status: "PENDING",
  comment: null,
  submittedAt: "2026-12-23T12:00:00",
});

describe("readOfficeQueuePage", () => {
  it("reads items, total, page, and pageSize", () => {
    const page = readOfficeQueuePage({
      items: [
        {
          stepId: 1,
          requestId: 10,
          studentName: "Selam Tesfaye",
          universityId: "UGR/1001/16",
          departmentName: "Computer Science",
          officeName: "Library",
          officeType: "LIBRARY",
          requestType: "graduation",
          academicYear: "2026",
          status: "PENDING",
          comment: null,
          submittedAt: "2026-12-23T12:00:00",
        },
      ],
      total: 21,
      page: 2,
      pageSize: 20,
    });
    assert.equal(page?.entries[0]?.stepId, 1);
    assert.equal(page?.total, 21);
    assert.equal(page?.page, 2);
    assert.equal(page?.pageSize, 20);
  });

  it("rejects the old array payload", () => {
    assert.equal(readOfficeQueuePage([entry(1)]), null);
  });
});

describe("queuePageCount", () => {
  it("keeps at least one page and rounds up leftover rows", () => {
    assert.equal(queuePageCount(0, 20), 1);
    assert.equal(queuePageCount(20, 20), 1);
    assert.equal(queuePageCount(21, 20), 2);
  });
});
