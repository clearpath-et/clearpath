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
      return type;
  }
}
