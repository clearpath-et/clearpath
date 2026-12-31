export function officeTypeLabel(type: string): string {
  switch (type) {
    case "LIBRARY":
      return "Library";
    case "DORMITORY":
      return "Dormitory";
    case "CAFETERIA":
      return "Cafeteria";
    case "DEPARTMENT":
      return "Department";
    case "REGISTRAR":
      return "Registrar";
    default:
      return type
        .toLowerCase()
        .split("_")
        .filter(Boolean)
        .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
        .join(" ");
  }
}

export type AdminOfficeSaveOutcome =
  | { ok: true; office: { id: number; name: string; type: string } }
  | { ok: false; message: string };

export function officeTypeFromName(name: string): string {
  return name
    .trim()
    .toUpperCase()
    .replace(/[^A-Z0-9]+/g, "_")
    .replace(/^_+|_+$/g, "");
}

export async function createAdminOffice(
  name: string,
  type: string,
): Promise<AdminOfficeSaveOutcome> {
  try {
    const response = await fetch("/api/admin/offices", {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ name: name.trim(), type: type.trim() }),
    });
    const body: unknown = await response.json().catch(() => null);
    if (!response.ok) {
      const message =
        body && typeof body === "object" && "error" in body && typeof body.error === "string"
          ? body.error
          : "Could not save the office. Try again.";
      return { ok: false, message };
    }
    if (
      !body ||
      typeof body !== "object" ||
      !("success" in body) ||
      body.success !== true ||
      !("data" in body) ||
      !body.data ||
      typeof body.data !== "object"
    ) {
      return { ok: false, message: "Could not save the office. Try again." };
    }
    const data = body.data as { id?: unknown; name?: unknown; type?: unknown };
    if (typeof data.id !== "number" || typeof data.name !== "string" || typeof data.type !== "string") {
      return { ok: false, message: "Could not save the office. Try again." };
    }
    return { ok: true, office: { id: data.id, name: data.name, type: data.type } };
  } catch {
    return {
      ok: false,
      message: "Could not reach the server. Check your connection and try again.",
    };
  }
}
