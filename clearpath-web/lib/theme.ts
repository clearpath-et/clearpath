export type ThemeName = "light" | "dark";

export const THEME_STORAGE_KEY = "clearpath.theme";

export const THEME_COLORS = {
  light: {
    background: "#f3f4f6",
    surface: "#ffffff",
    ink: "#111827",
    muted: "#4b5563",
    primary: "#1d4ed8",
    link: "#1d4ed8",
    pending: "#b45309",
    approved: "#15803d",
    rejected: "#b91c1c",
    pendingInk: "#92400e",
    approvedInk: "#166534",
    rejectedInk: "#991b1b",
  },
  dark: {
    background: "#0b1220",
    surface: "#111827",
    ink: "#f9fafb",
    muted: "#d1d5db",
    primary: "#1d4ed8",
    link: "#93c5fd",
    pending: "#b45309",
    approved: "#15803d",
    rejected: "#b91c1c",
    pendingInk: "#fbbf24",
    approvedInk: "#86efac",
    rejectedInk: "#fca5a5",
  },
} as const;

export function isThemeName(value: unknown): value is ThemeName {
  return value === "light" || value === "dark";
}

export function readStoredTheme(
  storage: Pick<Storage, "getItem"> | null | undefined = defaultStorage(),
): ThemeName | null {
  if (!storage) return null;
  try {
    const raw = storage.getItem(THEME_STORAGE_KEY);
    return isThemeName(raw) ? raw : null;
  } catch {
    return null;
  }
}

export function storeTheme(
  theme: ThemeName,
  storage: Pick<Storage, "setItem"> | null | undefined = defaultStorage(),
): void {
  if (!storage) return;
  try {
    storage.setItem(THEME_STORAGE_KEY, theme);
  } catch {
    // The page still works if the device blocks storage.
  }
}

export function resolveTheme(
  stored: ThemeName | null,
  prefersDark: boolean,
): ThemeName {
  if (stored) return stored;
  return prefersDark ? "dark" : "light";
}

export function applyThemeClass(theme: ThemeName, root: { classList: DOMTokenList } | null): void {
  if (!root) return;
  root.classList.toggle("dark", theme === "dark");
}

function channel(value: number): number {
  const scaled = value / 255;
  return scaled <= 0.04045 ? scaled / 12.92 : ((scaled + 0.055) / 1.055) ** 2.4;
}

export function relativeLuminance(hex: string): number {
  const value = hex.replace("#", "");
  const red = Number.parseInt(value.slice(0, 2), 16);
  const green = Number.parseInt(value.slice(2, 4), 16);
  const blue = Number.parseInt(value.slice(4, 6), 16);
  return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue);
}

export function contrastRatio(foreground: string, background: string): number {
  const first = relativeLuminance(foreground);
  const second = relativeLuminance(background);
  const lighter = Math.max(first, second);
  const darker = Math.min(first, second);
  return (lighter + 0.05) / (darker + 0.05);
}

function defaultStorage(): Pick<Storage, "getItem" | "setItem"> | null {
  if (typeof window === "undefined") return null;
  return window.localStorage;
}
