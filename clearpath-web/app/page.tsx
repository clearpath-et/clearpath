import type { Metadata } from "next";
import { LandingPage } from "@/components/home/landing-page";

export const metadata: Metadata = {
  title: "ClearPath",
  description: "One request. Every office. Zero queues.",
};

export const instant = false;

export default function Home() {
  return <LandingPage />;
}
