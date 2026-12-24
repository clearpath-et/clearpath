import type { Metadata } from "next";
import { RequestTracker } from "@/components/student/request-tracker";

export const metadata: Metadata = {
  title: "Tracker — ClearPath",
  description: "See which office is waiting, approved, or blocking your clearance.",
};

export const instant = false;

export default function StudentRequestsPage() {
  return <RequestTracker />;
}
