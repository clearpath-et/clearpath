"use client";

import { useLanguage } from "@/components/i18n/language-provider";
import type { Locale } from "@/lib/i18n";

const OPTIONS: Locale[] = ["en", "am"];

export function LanguageToggle() {
  const { locale, setLocale, t } = useLanguage();

  return (
    <div
      role="group"
      aria-label={t("lang.switch")}
      className="inline-flex min-h-11 items-center rounded-full border border-line bg-surface p-0.5"
    >
      {OPTIONS.map((option) => {
        const active = locale === option;
        return (
          <button
            key={option}
            type="button"
            aria-pressed={active}
            onClick={() => setLocale(option)}
            className={`min-h-10 min-w-10 rounded-full px-2.5 text-xs font-semibold transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
              active ? "bg-primary text-white" : "text-ink hover:bg-background"
            }`}
          >
            {option === "en" ? t("lang.english") : t("lang.amharic")}
          </button>
        );
      })}
    </div>
  );
}
