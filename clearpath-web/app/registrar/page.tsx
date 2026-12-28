import type { Metadata } from "next";
import { RegistrarQueue } from "@/components/registrar/registrar-queue";

export const metadata: Metadata = {
  title: "Registrar queue — ClearPath",
  description: "Review approved clearances and issue final registrar approval.",
};

export const instant = false;

export default function RegistrarHomePage() {
  return <RegistrarQueue initialStatus="READY_FOR_REGISTRAR" />;
}
