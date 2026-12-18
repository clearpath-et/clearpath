import { HealthCard } from "@/components/health-card";

export default function Home() {
  return (
    <main className="relative min-h-screen overflow-hidden">
      <svg
        aria-hidden
        viewBox="0 0 640 720"
        className="pointer-events-none absolute -left-16 top-8 hidden h-[120%] w-[58%] text-pine/15 lg:block"
        fill="none"
      >
        <path
          d="M48 660C190 540 170 390 300 300C430 210 400 90 590 36"
          stroke="currentColor"
          strokeWidth="1.5"
        />
        <circle cx="300" cy="300" r="5" fill="currentColor" />
        <circle cx="590" cy="36" r="5" fill="currentColor" />
      </svg>

      <div className="relative mx-auto flex min-h-screen max-w-6xl flex-col px-5 py-7 sm:px-10">
        <header className="flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="grid h-11 w-11 place-items-center rounded-2xl bg-pine text-sand">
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
              <p className="font-display text-2xl leading-none tracking-tight">ClearPath</p>
              <p className="mt-1 text-[11px] font-medium tracking-[0.22em] text-ink/50 uppercase">
                One origin
              </p>
            </div>
          </div>
          <p className="text-sm text-ink/55">Port 3000</p>
        </header>

        <section className="grid items-start gap-10 py-10 lg:grid-cols-[minmax(0,1.08fr)_minmax(280px,0.92fr)] lg:gap-16 lg:py-16">
          <div className="max-w-xl">
            <p className="text-xs font-medium tracking-[0.28em] text-pine uppercase">API health</p>
            <h1 className="mt-4 font-display text-[3.15rem] leading-[0.95] tracking-tight text-balance sm:text-7xl">
              The site and the API share one road.
            </h1>
            <p className="mt-6 max-w-md text-lg leading-relaxed text-ink/75">
              The health check calls <span className="font-medium text-ink">/api/health</span> on
              this page. The login cookie never has to cross to another port.
            </p>
          </div>
          <HealthCard />
        </section>

        <footer className="mt-auto flex flex-wrap items-center justify-between gap-3 border-t border-line pt-5 text-sm text-ink/55">
          <span>Same address. Cookies included.</span>
          <span>ClearPath</span>
        </footer>
      </div>
    </main>
  );
}
