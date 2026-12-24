import type { Metadata } from "next";
import { RequestDetail } from "@/components/student/request-detail";

export const metadata: Metadata = {
  title: "Tracker — ClearPath",
  description: "See which office is waiting, approved, or blocking this clearance.",
};

export const instant = false;

export default async function StudentRequestDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  return <RequestDetail requestId={id} />;
}
