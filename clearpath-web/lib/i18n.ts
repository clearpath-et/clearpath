export type Locale = "en" | "am";

export const DEFAULT_LOCALE: Locale = "en";
export const LOCALE_STORAGE_KEY = "clearpath.locale";

export type MessageKey =
  | "nav.home"
  | "nav.newRequest"
  | "nav.request"
  | "nav.alerts"
  | "nav.history"
  | "nav.queue"
  | "nav.completed"
  | "nav.reports"
  | "nav.offices"
  | "nav.users"
  | "nav.account"
  | "status.pending"
  | "status.approved"
  | "status.rejected"
  | "office.library"
  | "office.dormitory"
  | "office.cafeteria"
  | "office.department"
  | "office.registrar"
  | "office.finance"
  | "office.sports"
  | "role.student"
  | "role.registrar"
  | "role.admin"
  | "role.office"
  | "role.department"
  | "action.logout"
  | "action.loggingOut"
  | "lang.english"
  | "lang.amharic"
  | "lang.switch"
  | "theme.toDark"
  | "theme.toLight";

const MESSAGES: Record<Locale, Record<MessageKey, string>> = {
  en: {
    "nav.home": "Home",
    "nav.newRequest": "New request",
    "nav.request": "Request",
    "nav.alerts": "Alerts",
    "nav.history": "History",
    "nav.queue": "Queue",
    "nav.completed": "Completed",
    "nav.reports": "Reports",
    "nav.offices": "Offices",
    "nav.users": "Users",
    "nav.account": "Account",
    "status.pending": "Pending",
    "status.approved": "Approved",
    "status.rejected": "Rejected",
    "office.library": "Library",
    "office.dormitory": "Dormitory",
    "office.cafeteria": "Cafeteria",
    "office.department": "Department",
    "office.registrar": "Registrar",
    "office.finance": "Finance",
    "office.sports": "Sports",
    "role.student": "Student",
    "role.registrar": "Registrar",
    "role.admin": "Admin",
    "role.office": "Office",
    "role.department": "Department",
    "action.logout": "Log out",
    "action.loggingOut": "Logging out...",
    "lang.english": "EN",
    "lang.amharic": "አማ",
    "lang.switch": "Language",
    "theme.toDark": "Switch to dark theme",
    "theme.toLight": "Switch to light theme",
  },
  am: {
    "nav.home": "መነሻ",
    "nav.newRequest": "አዲስ ጥያቄ",
    "nav.request": "ጥያቄ",
    "nav.alerts": "ማስታወቂያ",
    "nav.history": "ታሪክ",
    "nav.queue": "ወረፋ",
    "nav.completed": "የተጠናቀቁ",
    "nav.reports": "ሪፖርቶች",
    "nav.offices": "ቢሮዎች",
    "nav.users": "ተጠቃሚዎች",
    "nav.account": "መለያ",
    "status.pending": "በመጠባበቅ ላይ",
    "status.approved": "ጸድቋል",
    "status.rejected": "ተቀባይነት አላገኘም",
    "office.library": "ቤተ-መጻሕፍት",
    "office.dormitory": "መኝታ ክፍል",
    "office.cafeteria": "ካፌቴሪያ",
    "office.department": "ዲፓርትመንት",
    "office.registrar": "ሬጅስትራር",
    "office.finance": "ፋይናንስ",
    "office.sports": "ስፖርት",
    "role.student": "ተማሪ",
    "role.registrar": "ሬጅስትራር",
    "role.admin": "አስተዳዳሪ",
    "role.office": "ቢሮ",
    "role.department": "ዲፓርትመንት",
    "action.logout": "ውጣ",
    "action.loggingOut": "በመውጣት ላይ...",
    "lang.english": "EN",
    "lang.amharic": "አማ",
    "lang.switch": "ቋንቋ",
    "theme.toDark": "ወደ ጨለማ ገጽታ ቀይር",
    "theme.toLight": "ወደ ብርሃን ገጽታ ቀይር",
  },
};

const OFFICE_KEYS: Record<string, MessageKey> = {
  LIBRARY: "office.library",
  DORMITORY: "office.dormitory",
  CAFETERIA: "office.cafeteria",
  DEPARTMENT: "office.department",
  REGISTRAR: "office.registrar",
  FINANCE: "office.finance",
  SPORTS: "office.sports",
};

const OFFICE_NAME_KEYS: Record<string, MessageKey> = {
  library: "office.library",
  dormitory: "office.dormitory",
  cafeteria: "office.cafeteria",
  department: "office.department",
  registrar: "office.registrar",
  finance: "office.finance",
  sports: "office.sports",
};

export function isLocale(value: unknown): value is Locale {
  return value === "en" || value === "am";
}

export function t(locale: Locale, key: MessageKey): string {
  return MESSAGES[locale][key];
}

export function statusLabel(
  locale: Locale,
  status: "pending" | "approved" | "rejected",
): string {
  return t(locale, `status.${status}`);
}

export function officeLabel(
  locale: Locale,
  officeType: string | null | undefined,
  fallbackName: string,
): string {
  const typeKey = officeType ? OFFICE_KEYS[officeType.trim().toUpperCase()] : undefined;
  if (typeKey) return t(locale, typeKey);
  const nameKey = OFFICE_NAME_KEYS[fallbackName.trim().toLowerCase()];
  if (nameKey) return t(locale, nameKey);
  return fallbackName;
}

export function readStoredLocale(
  storage: Pick<Storage, "getItem"> | null | undefined = defaultStorage(),
): Locale {
  if (!storage) return DEFAULT_LOCALE;
  try {
    const raw = storage.getItem(LOCALE_STORAGE_KEY);
    return isLocale(raw) ? raw : DEFAULT_LOCALE;
  } catch {
    return DEFAULT_LOCALE;
  }
}

export function storeLocale(
  locale: Locale,
  storage: Pick<Storage, "setItem"> | null | undefined = defaultStorage(),
): void {
  if (!storage) return;
  try {
    storage.setItem(LOCALE_STORAGE_KEY, locale);
  } catch {
    // The page still works if the device blocks storage.
  }
}

function defaultStorage(): Pick<Storage, "getItem" | "setItem"> | null {
  if (typeof window === "undefined") return null;
  return window.localStorage;
}
