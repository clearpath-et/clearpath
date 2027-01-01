import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  THEME_COLORS,
  THEME_STORAGE_KEY,
  contrastRatio,
  readStoredTheme,
  resolveTheme,
  storeTheme,
} from "./theme.ts";

describe("stored theme", () => {
  it("remembers dark and ignores an unknown value", () => {
    const memory = new Map<string, string>();
    const storage = {
      getItem: (key: string) => memory.get(key) ?? null,
      setItem: (key: string, value: string) => {
        memory.set(key, value);
      },
    };

    assert.equal(readStoredTheme(storage), null);
    storeTheme("dark", storage);
    assert.equal(memory.get(THEME_STORAGE_KEY), "dark");
    assert.equal(readStoredTheme(storage), "dark");
    memory.set(THEME_STORAGE_KEY, "sepia");
    assert.equal(readStoredTheme(storage), null);
  });

  it("uses the saved choice before the system preference", () => {
    assert.equal(resolveTheme("light", true), "light");
    assert.equal(resolveTheme("dark", false), "dark");
    assert.equal(resolveTheme(null, true), "dark");
    assert.equal(resolveTheme(null, false), "light");
  });
});

describe("theme contrast", () => {
  it("keeps the same status colors in both themes", () => {
    assert.equal(THEME_COLORS.light.pending, THEME_COLORS.dark.pending);
    assert.equal(THEME_COLORS.light.approved, THEME_COLORS.dark.approved);
    assert.equal(THEME_COLORS.light.rejected, THEME_COLORS.dark.rejected);
    assert.equal(THEME_COLORS.light.primary, THEME_COLORS.dark.primary);
  });

  it("keeps card text, badges, and buttons at WCAG AA contrast", () => {
    for (const theme of [THEME_COLORS.light, THEME_COLORS.dark]) {
      assert.ok(contrastRatio(theme.ink, theme.surface) >= 4.5);
      assert.ok(contrastRatio(theme.muted, theme.surface) >= 4.5);
      assert.ok(contrastRatio(theme.link, theme.surface) >= 4.5);
      assert.ok(contrastRatio("#ffffff", theme.primary) >= 4.5);
      assert.ok(contrastRatio("#ffffff", theme.approved) >= 4.5);
      assert.ok(contrastRatio("#ffffff", theme.rejected) >= 4.5);
      assert.ok(contrastRatio(theme.pendingInk, theme.surface) >= 4.5);
      assert.ok(contrastRatio(theme.approvedInk, theme.surface) >= 4.5);
      assert.ok(contrastRatio(theme.rejectedInk, theme.surface) >= 4.5);
    }
  });
});
