import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  DEFAULT_LOCALE,
  LOCALE_STORAGE_KEY,
  officeLabel,
  readStoredLocale,
  statusLabel,
  storeLocale,
  t,
} from "./i18n.ts";

describe("i18n labels", () => {
  it("defaults to English", () => {
    assert.equal(DEFAULT_LOCALE, "en");
    assert.equal(t("en", "nav.home"), "Home");
    assert.equal(t("en", "nav.request"), "Request");
    assert.equal(t("en", "nav.alerts"), "Alerts");
    assert.equal(t("en", "theme.toDark"), "Switch to dark theme");
    assert.equal(statusLabel("en", "pending"), "Pending");
    assert.equal(officeLabel("en", "LIBRARY", "Library"), "Library");
  });

  it("translates nav, statuses, and office names to Amharic", () => {
    assert.equal(t("am", "nav.home"), "መነሻ");
    assert.equal(t("am", "nav.history"), "ታሪክ");
    assert.equal(t("am", "nav.request"), "ጥያቄ");
    assert.equal(t("am", "nav.alerts"), "ማስታወቂያ");
    assert.equal(t("am", "theme.toLight"), "ወደ ብርሃን ገጽታ ቀይር");
    assert.equal(statusLabel("am", "approved"), "ጸድቋል");
    assert.equal(statusLabel("am", "rejected"), "ተቀባይነት አላገኘም");
    assert.equal(officeLabel("am", "CAFETERIA", "Cafeteria"), "ካፌቴሪያ");
    assert.equal(officeLabel("am", null, "Library"), "ቤተ-መጻሕፍት");
  });

  it("keeps an unknown office name as written", () => {
    assert.equal(officeLabel("am", "CAMPUS_CLINIC", "Campus Clinic"), "Campus Clinic");
  });
});

describe("stored locale", () => {
  it("remembers Amharic and falls back to English", () => {
    const memory = new Map<string, string>();
    const storage = {
      getItem: (key: string) => memory.get(key) ?? null,
      setItem: (key: string, value: string) => {
        memory.set(key, value);
      },
    };

    assert.equal(readStoredLocale(storage), "en");
    storeLocale("am", storage);
    assert.equal(memory.get(LOCALE_STORAGE_KEY), "am");
    assert.equal(readStoredLocale(storage), "am");
    memory.set(LOCALE_STORAGE_KEY, "om");
    assert.equal(readStoredLocale(storage), "en");
  });
});
