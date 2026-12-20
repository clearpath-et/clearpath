import type { InputHTMLAttributes, SelectHTMLAttributes } from "react";

type BaseFieldProps = {
  id: string;
  label: string;
  hint?: string;
  error?: string;
};

type FieldProps = InputHTMLAttributes<HTMLInputElement> & BaseFieldProps;

type SelectFieldProps = SelectHTMLAttributes<HTMLSelectElement> & BaseFieldProps;

function fieldClasses(hasError: boolean, className: string): string {
  const border = hasError
    ? "border-rejected focus-visible:outline-rejected"
    : "border-line focus-visible:outline-primary";
  return `min-h-11 rounded-xl border bg-surface px-3 text-base text-ink outline-none focus-visible:outline-2 focus-visible:outline-offset-2 ${border} ${className}`;
}

function describedBy(id: string, hint?: string, error?: string): string | undefined {
  const ids: string[] = [];
  if (error) ids.push(`${id}-error`);
  if (hint) ids.push(`${id}-hint`);
  return ids.length > 0 ? ids.join(" ") : undefined;
}

export function Field({ id, label, hint, error, className = "", ...props }: FieldProps) {
  const hintId = hint ? `${id}-hint` : undefined;
  const errorId = error ? `${id}-error` : undefined;
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={id} className="text-sm font-medium text-ink">
        {label}
      </label>
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy(id, hint, error)}
        className={fieldClasses(Boolean(error), className)}
        {...props}
      />
      {error ? (
        <p id={errorId} role="alert" className="text-sm text-rejected">
          {error}
        </p>
      ) : null}
      {hint ? (
        <p id={hintId} className="text-sm text-muted">
          {hint}
        </p>
      ) : null}
    </div>
  );
}

export function SelectField({
  id,
  label,
  hint,
  error,
  className = "",
  children,
  ...props
}: SelectFieldProps) {
  const hintId = hint ? `${id}-hint` : undefined;
  const errorId = error ? `${id}-error` : undefined;
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={id} className="text-sm font-medium text-ink">
        {label}
      </label>
      <select
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy(id, hint, error)}
        className={fieldClasses(Boolean(error), className)}
        {...props}
      >
        {children}
      </select>
      {error ? (
        <p id={errorId} role="alert" className="text-sm text-rejected">
          {error}
        </p>
      ) : null}
      {hint ? (
        <p id={hintId} className="text-sm text-muted">
          {hint}
        </p>
      ) : null}
    </div>
  );
}
