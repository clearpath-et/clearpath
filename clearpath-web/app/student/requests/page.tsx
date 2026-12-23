import type { Metadata } from "next";
import { RequestTracker } from "@/components/student/request-tracker";

export const metadata: Metadata = {
  title: "Your requests — ClearPath",
  description: "See the clearance requests you have submitted.",
};

export const instant = false;

export default function StudentRequestsPage() {
  return <RequestTracker />;
}
