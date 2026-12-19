import { HealthCard } from "@/components/health-card";

export default function Home() {
  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-6xl flex-col px-4 py-6 sm:px-8">
        <header className="flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="grid h-11 w-11 place-items-center rounded-2xl bg-primary text-white">
              <svg viewBox="0 0 32 32" className="h-6 w-6" fill="none" aria-hidden>
                <path
                  d="M8 24c0-7.5 2.2-9.5 8.5-9.5H24"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                />
                <circle cx="24" cy="14.5" r="2" fill="currentColor" />
                <circle cx="8" cy="24" r="1.6" fill="currentColor" />
              </svg>
            </span>
            <div>
              <p className="text-2xl font-semibold leading-none tracking-tight">ClearPath</p>
              <p className="mt-1 text-[11px] font-medium tracking-[0.22em] text-muted uppercase">
                One origin
              </p>
            </div>
          </div>
          <p className="text-sm text-muted">Port 3000</p>
        </header>

        <section className="grid items-start gap-8 py-8 lg:grid-cols-[minmax(0,1.08fr)_minmax(280px,0.92fr)] lg:gap-16 lg:py-14">
          <div className="max-w-xl">
            <p className="text-xs font-medium tracking-[0.28em] text-primary uppercase">API health</p>
            <h1 className="mt-4 text-[2.4rem] leading-[1.05] font-semibold tracking-tight text-balance sm:text-6xl">
              The site and the API share one road.
            </h1>
            <p className="mt-5 max-w-md text-base leading-relaxed text-muted sm:text-lg">
              The health check calls <span className="font-medium text-ink">/api/health</span> on
              this page. The login cookie never has to cross to another port.
            </p>
          </div>
          <HealthCard />
        </section>

        <footer className="mt-auto flex flex-wrap items-center justify-between gap-3 border-t border-line pt-5 text-sm text-muted">
          <span>Same address. Cookies included.</span>
          <span>ClearPath</span>
        </footer>
      </div>
    </main>
  );
}
