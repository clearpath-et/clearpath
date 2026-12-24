import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  formatBothCalendars,
  formatCertificateDate,
  toEthiopianDate,
} from "./ethiopianDate.ts";

describe("toEthiopianDate", () => {
  it("converts a known Tahsas date to the expected Ethiopian month and day", () => {
    const converted = toEthiopianDate("2027-01-02");
    assert.equal(converted?.day, 24);
    assert.equal(converted?.monthName, "Tahsas");
    assert.equal(converted?.year, 2019);
  });

  it("starts the Ethiopian year on Meskerem 1", () => {
    const converted = toEthiopianDate("2026-09-11");
    assert.equal(converted?.day, 1);
    assert.equal(converted?.monthName, "Meskerem");
    assert.equal(converted?.year, 2019);
  });

  it("keeps Pagume at the end of a leap Ethiopian year", () => {
    const converted = toEthiopianDate("2027-09-11");
    assert.equal(converted?.day, 6);
    assert.equal(converted?.monthName, "Pagume");
    assert.equal(converted?.year, 2019);
  });
});

describe("formatBothCalendars", () => {
  it("writes the Ethiopian date first and the Gregorian date in parentheses", () => {
    assert.equal(
      formatBothCalendars("2027-01-02T09:00:00"),
      "24 Tahsas 2019 E.C. (2 Jan 2027)",
    );
  });

  it("uses the same pair for a certificate issue date", () => {
    assert.equal(
      formatCertificateDate("2027-01-02"),
      "24 Tahsas 2019 E.C. (2 Jan 2027)",
    );
  });
});
