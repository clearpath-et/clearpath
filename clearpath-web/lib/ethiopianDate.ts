const ETHIOPIAN_MONTHS = [
  "Meskerem",
  "Tikimt",
  "Hidar",
  "Tahsas",
  "Tir",
  "Yekatit",
  "Megabit",
  "Miyazia",
  "Ginbot",
  "Sene",
  "Hamle",
  "Nehase",
  "Pagume",
] as const;

const GREGORIAN_MONTHS = [
  "Jan",
  "Feb",
  "Mar",
  "Apr",
  "May",
  "Jun",
  "Jul",
  "Aug",
  "Sep",
  "Oct",
  "Nov",
  "Dec",
] as const;

export type CalendarDate = {
  year: number;
  month: number;
  day: number;
};

export type EthiopianDate = CalendarDate & {
  monthName: string;
};

export function isGregorianLeapYear(year: number): boolean {
  return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
}

export function ethiopianNewYearDay(gregorianYear: number): number {
  return isGregorianLeapYear(gregorianYear + 1) ? 12 : 11;
}

export function parseCalendarDate(value: string | Date): CalendarDate | null {
  if (value instanceof Date) {
    if (Number.isNaN(value.getTime())) return null;
    return {
      year: value.getFullYear(),
      month: value.getMonth() + 1,
      day: value.getDate(),
    };
  }

  const match = value.trim().match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (match) {
    const year = Number(match[1]);
    const month = Number(match[2]);
    const day = Number(match[3]);
    if (!isValidGregorianDate(year, month, day)) return null;
    return { year, month, day };
  }

  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return null;
  return {
    year: parsed.getFullYear(),
    month: parsed.getMonth() + 1,
    day: parsed.getDate(),
  };
}

export function toEthiopianDate(value: string | Date | CalendarDate): EthiopianDate | null {
  const gregorian = isCalendarDate(value) ? value : parseCalendarDate(value);
  if (!gregorian || !isValidGregorianDate(gregorian.year, gregorian.month, gregorian.day)) {
    return null;
  }

  const newYearDay = ethiopianNewYearDay(gregorian.year);
  const onOrAfterNewYear =
    gregorian.month > 9 || (gregorian.month === 9 && gregorian.day >= newYearDay);

  const ethiopianYear = onOrAfterNewYear ? gregorian.year - 7 : gregorian.year - 8;
  const startYear = onOrAfterNewYear ? gregorian.year : gregorian.year - 1;
  const startDay = ethiopianNewYearDay(startYear);
  const days = daysBetween(
    { year: startYear, month: 9, day: startDay },
    gregorian,
  );

  const month = Math.floor(days / 30) + 1;
  const day = (days % 30) + 1;
  const monthName = ETHIOPIAN_MONTHS[month - 1];
  if (!monthName) return null;

  return { year: ethiopianYear, month, day, monthName };
}

export function formatGregorianDate(value: string | Date | CalendarDate): string | null {
  const gregorian = isCalendarDate(value) ? value : parseCalendarDate(value);
  if (!gregorian || !isValidGregorianDate(gregorian.year, gregorian.month, gregorian.day)) {
    return null;
  }
  return `${gregorian.day} ${GREGORIAN_MONTHS[gregorian.month - 1]} ${gregorian.year}`;
}

export function formatEthiopianDate(value: string | Date | CalendarDate): string | null {
  const ethiopian = toEthiopianDate(value);
  if (!ethiopian) return null;
  return `${ethiopian.day} ${ethiopian.monthName} ${ethiopian.year} E.C.`;
}

export function formatBothCalendars(value: string | Date | CalendarDate | null): string | null {
  if (value == null) return null;
  const ethiopian = formatEthiopianDate(value);
  const gregorian = formatGregorianDate(value);
  if (!ethiopian || !gregorian) return null;
  return `${ethiopian} (${gregorian})`;
}

export function formatCertificateDate(value: string | Date | CalendarDate | null): string | null {
  return formatBothCalendars(value);
}

function isCalendarDate(value: string | Date | CalendarDate): value is CalendarDate {
  return typeof value === "object" && !(value instanceof Date) && "year" in value;
}

function isValidGregorianDate(year: number, month: number, day: number): boolean {
  if (!Number.isInteger(year) || !Number.isInteger(month) || !Number.isInteger(day)) return false;
  if (month < 1 || month > 12 || day < 1) return false;
  const lengths = [31, isGregorianLeapYear(year) ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  return day <= lengths[month - 1];
}

function daysBetween(start: CalendarDate, end: CalendarDate): number {
  const startUtc = Date.UTC(start.year, start.month - 1, start.day);
  const endUtc = Date.UTC(end.year, end.month - 1, end.day);
  return Math.round((endUtc - startUtc) / 86_400_000);
}
