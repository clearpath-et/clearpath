import type { Metadata } from "next";
import { CompletedClearances } from "@/components/registrar/completed-clearances";

export const metadata: Metadata = {
  title: "Completed clearances — ClearPath",
  description: "View finalized student clearances and issued certificate verification codes.",
};

export const instant = false;

export default function RegistrarCompletedPage() {
  return <CompletedClearances />;
}
