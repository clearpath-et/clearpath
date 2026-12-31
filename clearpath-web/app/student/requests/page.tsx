import type { Metadata } from "next";
import { RequestHistory } from "@/components/student/request-history";

export const metadata: Metadata = {
  title: "History — ClearPath",
  description: "See this year’s request and older clearance requests.",
};

export const instant = false;

export default function StudentRequestsPage() {
  return <RequestHistory />;
}
