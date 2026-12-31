export type Language = "en" | "am";

export const DEFAULT_LANGUAGE: Language = "en";
export const LANGUAGE_STORAGE_KEY = "clearpath.language";

const NAV_LABELS_AM: Record<string, string> = {
  Home: "መነሻ",
  "New request": "አዲስ ጥያቄ",
  Tracker: "መከታተያ",
  History: "ታሪክ",
  Queue: "ወረፋ",
  Completed: "የተጠናቀቁ",
  Reports: "ሪፖርቶች",
  Offices: "ቢሮዎች",
  Users: "ተጠቃሚዎች",
  "Log out": "ውጣ",
  "Logging out...": "በመውጣት ላይ...",
};

const STATUS_LABELS: Record<string, { en: string; am: string }> = {
  pending: { en: "Pending", am: "በመጠባበቅ ላይ" },
  approved: { en: "Approved", am: "ጸድቋል" },
  rejected: { en: "Rejected", am: "ተቀባይነት አላገኘም" },
  PENDING: { en: "Pending", am: "በመጠባበቅ ላይ" },
  APPROVED: { en: "Approved", am: "ጸድቋል" },
  REJECTED: { en: "Rejected", am: "ተቀባይነት አላገኘም" },
  DRAFT: { en: "Draft", am: "ረቂቅ" },
  SUBMITTED: { en: "Submitted", am: "ቀርቧል" },
  IN_PROGRESS: { en: "In progress", am: "በሂደት ላይ" },
  READY_FOR_REGISTRAR: { en: "Ready for registrar", am: "ለሬጅስትራር ዝግጁ" },
  COMPLETED: { en: "Completed", am: "ተጠናቋል" },
  CANCELLED: { en: "Cancelled", am: "ተሰርዟል" },
};

const OFFICE_LABELS_AM: Record<string, string> = {
  Library: "ቤተ መጻሕፍት",
  Dormitory: "መኝታ ቤት",
  Cafeteria: "ካፌቴሪያ",
  Department: "ትምህርት ክፍል",
  "Department Head": "ትምህርት ክፍል",
  Registrar: "ሬጅስትራር",
  Office: "ቢሮ",
  Student: "ተማሪ",
  Admin: "አስተዳዳሪ",
};

export function isLanguage(value: unknown): value is Language {
  return value === "en" || value === "am";
}

export function readStoredLanguage(): Language {
  if (typeof window === "undefined") return DEFAULT_LANGUAGE;
  try {
    const stored = window.localStorage.getItem(LANGUAGE_STORAGE_KEY);
    return isLanguage(stored) ? stored : DEFAULT_LANGUAGE;
  } catch {
    return DEFAULT_LANGUAGE;
  }
}

export function saveLanguage(language: Language): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(LANGUAGE_STORAGE_KEY, language);
  } catch {
    // Ignore storage quota or privacy mode errors.
  }
}

export function nextLanguage(language: Language): Language {
  return language === "en" ? "am" : "en";
}

export function translateNavLabel(label: string, language: Language): string {
  if (language === "en") return label;
  return NAV_LABELS_AM[label] ?? label;
}

export function translateStatus(status: string, language: Language): string {
  const entry = STATUS_LABELS[status];
  if (entry) return entry[language];
  return status;
}

export function translateOfficeName(name: string, language: Language): string {
  if (language === "en") return name;
  const trimmed = name.trim();
  return OFFICE_LABELS_AM[trimmed] ?? name;
}
