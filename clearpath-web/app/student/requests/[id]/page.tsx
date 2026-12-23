import type { Metadata } from "next";
import { RequestDetail } from "@/components/student/request-detail";

export const metadata: Metadata = {
  title: "Request — ClearPath",
  description: "See the office steps for one clearance request.",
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
