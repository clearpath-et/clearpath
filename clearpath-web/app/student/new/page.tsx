import type { Metadata } from "next";
import { RequestForm } from "@/components/student/request-form";

export const metadata: Metadata = {
  title: "New request — ClearPath",
  description: "Submit a clearance request for this academic year.",
};

export const instant = false;

export default function NewStudentRequestPage() {
  return <RequestForm />;
}
