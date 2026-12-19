"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Field } from "@/components/ui/field";
import { Modal } from "@/components/ui/modal";
import { Skeleton } from "@/components/ui/skeleton";
import { StatusBadge } from "@/components/ui/status-badge";
import { Toast } from "@/components/ui/toast";

export default function UiDemoPage() {
  const [modalOpen, setModalOpen] = useState(false);
  const [toast, setToast] = useState<"success" | "error" | null>(null);

  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex max-w-3xl flex-col gap-8 px-4 py-6 sm:px-8">
        <header>
          <p className="text-xs font-medium tracking-[0.22em] text-primary uppercase">Shared UI</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight">ClearPath pieces</h1>
          <p className="mt-2 text-sm leading-relaxed text-muted">
            Buttons, cards, badges, and messages used by the tracker, the office queue, and the
            forms.
          </p>
        </header>

        <Card>
          <h2 className="text-lg font-semibold">Buttons</h2>
          <div className="mt-4 flex flex-wrap gap-3">
            <Button>Primary</Button>
            <Button variant="secondary">Secondary</Button>
            <Button variant="danger">Reject</Button>
            <Button disabled>Disabled</Button>
          </div>
        </Card>

        <Card>
          <h2 className="text-lg font-semibold">Status badges</h2>
          <div className="mt-4 flex flex-wrap gap-3">
            <StatusBadge status="pending" />
            <StatusBadge status="approved" />
            <StatusBadge status="rejected" />
          </div>
        </Card>

        <Card>
          <h2 className="text-lg font-semibold">Labeled input</h2>
          <form className="mt-4 flex flex-col gap-4" onSubmit={(event) => event.preventDefault()}>
            <Field
              id="university-id"
              label="University ID"
              name="universityId"
              autoComplete="username"
              hint="Use the ID printed on your student card."
            />
            <Field id="password" label="Password" name="password" type="password" />
            <Button type="submit">Save</Button>
          </form>
        </Card>

        <Card>
          <h2 className="text-lg font-semibold">Skeleton</h2>
          <div className="mt-4 space-y-3" aria-busy="true" aria-live="polite">
            <p className="sr-only">Loading requests</p>
            <Skeleton className="h-10 w-40" />
            <Skeleton className="h-4 w-full" />
            <Skeleton className="h-4 w-3/4" />
          </div>
        </Card>

        <EmptyState
          title="No requests yet"
          detail="When you start a clearance request, it will show up here."
          action={<Button>Start a request</Button>}
        />

        <Card>
          <h2 className="text-lg font-semibold">Modal</h2>
          <p className="mt-2 text-sm text-muted">
            Open it with the keyboard. Escape or Close returns focus to this button.
          </p>
          <div className="mt-4">
            <Button onClick={() => setModalOpen(true)}>Open modal</Button>
          </div>
        </Card>

        <Card>
          <h2 className="text-lg font-semibold">Toast</h2>
          <div className="mt-4 flex flex-wrap gap-3">
            <Button onClick={() => setToast("success")}>Show success</Button>
            <Button variant="danger" onClick={() => setToast("error")}>
              Show error
            </Button>
          </div>
          {toast ? (
            <div className="mt-4">
              <Toast
                tone={toast}
                title={toast === "success" ? "Request saved" : "Could not save"}
                message={
                  toast === "success"
                    ? "The office will see this request in the queue."
                    : "Check the form and try again."
                }
                onDismiss={() => setToast(null)}
              />
            </div>
          ) : null}
        </Card>
      </div>

      <Modal open={modalOpen} title="Reject this step?" onClose={() => setModalOpen(false)}>
        <p className="text-sm leading-relaxed text-muted">
          The student will see the reason and can ask for a re-check.
        </p>
        <div className="mt-4">
          <Field id="reject-reason" label="Reason" name="reason" />
        </div>
        <div className="mt-5 flex flex-wrap gap-3">
          <Button variant="danger" onClick={() => setModalOpen(false)}>
            Reject
          </Button>
          <Button variant="secondary" onClick={() => setModalOpen(false)}>
            Cancel
          </Button>
        </div>
      </Modal>
    </main>
  );
}
