import type { Metadata } from "next";
import { RegistrarQueue } from "@/components/registrar/registrar-queue";

export const metadata: Metadata = {
  title: "Ready for registrar — ClearPath",
  description: "Finalize clearance requests that every office has already approved.",
};

export const instant = false;

export default function RegistrarHomePage() {
  return <RegistrarQueue />;
}
