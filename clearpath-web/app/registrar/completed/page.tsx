import type { Metadata } from "next";
import { RegistrarQueue } from "@/components/registrar/registrar-queue";

export const metadata: Metadata = {
  title: "Completed clearances — ClearPath",
  description: "View finalized student clearances and issued certificate verification codes.",
};

export const instant = false;

export default function RegistrarCompletedPage() {
  return <RegistrarQueue initialStatus="COMPLETED" />;
}
