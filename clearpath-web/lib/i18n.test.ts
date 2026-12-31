import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  DEFAULT_LANGUAGE,
  isLanguage,
  nextLanguage,
  translateNavLabel,
  translateOfficeName,
  translateStatus,
} from "./i18n.ts";

describe("i18n", () => {
  it("defaults to English and toggles between en and am", () => {
    assert.equal(DEFAULT_LANGUAGE, "en");
    assert.equal(isLanguage("en"), true);
    assert.equal(isLanguage("am"), true);
    assert.equal(isLanguage("fr"), false);
    assert.equal(nextLanguage("en"), "am");
    assert.equal(nextLanguage("am"), "en");
  });

  it("translates navigation labels to Amharic and preserves English", () => {
    assert.equal(translateNavLabel("Home", "en"), "Home");
    assert.equal(translateNavLabel("Home", "am"), "መነሻ");
    assert.equal(translateNavLabel("New request", "am"), "አዲስ ጥያቄ");
    assert.equal(translateNavLabel("Tracker", "am"), "መከታተያ");
    assert.equal(translateNavLabel("Log out", "am"), "ውጣ");
  });

  it("translates statuses to English and Amharic", () => {
    assert.equal(translateStatus("PENDING", "en"), "Pending");
    assert.equal(translateStatus("PENDING", "am"), "በመጠባበቅ ላይ");
    assert.equal(translateStatus("APPROVED", "am"), "ጸድቋል");
    assert.equal(translateStatus("REJECTED", "am"), "ተቀባይነት አላገኘም");
    assert.equal(translateStatus("CANCELLED", "am"), "ተሰርዟል");
  });

  it("translates known office names and keeps unknown names", () => {
    assert.equal(translateOfficeName("Library", "en"), "Library");
    assert.equal(translateOfficeName("Library", "am"), "ቤተ መጻሕፍት");
    assert.equal(translateOfficeName("Dormitory", "am"), "መኝታ ቤት");
    assert.equal(translateOfficeName("Cafeteria", "am"), "ካፌቴሪያ");
    assert.equal(translateOfficeName("Department", "am"), "ትምህርት ክፍል");
    assert.equal(translateOfficeName("Registrar", "am"), "ሬጅስትራር");
    assert.equal(translateOfficeName("Software Engineering", "am"), "Software Engineering");
  });
});
