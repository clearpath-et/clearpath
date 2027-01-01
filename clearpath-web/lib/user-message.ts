const STACK_MARKERS =
  /\n\s*at\s+\S+|Exception in thread|Caused by:|java\.|javax\.|org\.apache|stack trace/i;

export function friendlyApiMessage(
  raw: string | null | undefined,
  fallback: string,
): string {
  if (typeof raw !== "string") return fallback;
  const text = raw.trim();
  if (!text) return fallback;
  if (text.length > 180) return fallback;
  if (STACK_MARKERS.test(text)) return fallback;
  if (/<\/?[a-z][\s\S]*>/i.test(text)) return fallback;
  return text;
}
