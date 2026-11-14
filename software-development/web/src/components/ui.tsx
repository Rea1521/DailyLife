import { createContext, useCallback, useContext, useEffect, useId, useMemo, useRef, useState, type ReactNode } from 'react';
import { ApiError } from '../api/client';

// ---------------------------------------------------------------- small pieces

export function Spinner({ label = 'Loading' }: { label?: string }) {
  return (
    <div role="status" className="flex items-center gap-3 py-6 text-sm text-muted">
      <span className="h-4 w-4 animate-spin rounded-full border-2 border-line-strong border-t-accent" aria-hidden="true" />
      {label}
    </div>
  );
}

export function ErrorNote({ error, retry }: { error: unknown; retry?: () => void }) {
  const message = error instanceof Error ? error.message : 'Something went wrong.';
  return (
    <div role="alert" className="flex flex-wrap items-center justify-between gap-3 rounded-[10px] border border-warn-line bg-warn-soft px-4 py-3 text-sm text-warn">
      <span>{message}</span>
      {retry && <button type="button" className="btn" onClick={retry}>Try again</button>}
    </div>
  );
}

/** Lists the API's field messages (422) or the general message. */
export function FormError({ error }: { error: unknown }) {
  if (!error) return null;
  const details = error instanceof ApiError ? error.details : [];
  const message = error instanceof Error ? error.message : 'Something went wrong.';
  return (
    <div role="alert" className="rounded-[10px] border border-warn-line bg-warn-soft px-4 py-3 text-sm text-warn">
      {details.length > 0
        ? <ul className="m-0 list-none p-0">{details.map((d, i) => <li key={i}>{d.message}</li>)}</ul>
        : message}
    </div>
  );
}

export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="px-4 py-10 text-center">
      <p className="h-display m-0 text-lg font-semibold">{title}</p>
      {children && <p className="mx-auto mt-2 max-w-sm text-sm text-muted">{children}</p>}
    </div>
  );
}

export function Field({ label, error, children, hint }: {
  label: string; error?: string; hint?: string; children: (id: string) => ReactNode;
}) {
  const id = useId();
  return (
    <div>
      <label htmlFor={id} className="label">{label}</label>
      {children(id)}
      {hint && !error && <p className="mt-1 text-sm text-muted">{hint}</p>}
      {error && <p className="field-error" role="alert">{error}</p>}
    </div>
  );
}

// ---------------------------------------------------------------- sheet (drawer on wide screens, full screen on phones)

export function Sheet({ title, onClose, children, footer, wide }: {
  title: string; onClose: () => void; children: ReactNode; footer?: ReactNode; wide?: boolean;
}) {
  const panel = useRef<HTMLDivElement>(null);
  const titleId = useId();

  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null;
    const first = panel.current?.querySelector<HTMLElement>('[data-autofocus], input, textarea, select, button');
    first?.focus();
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.stopPropagation(); onClose(); } };
    document.addEventListener('keydown', onKey);
    return () => { document.removeEventListener('keydown', onKey); previous?.focus?.(); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <div className="fixed inset-0 z-40 flex justify-end">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} aria-hidden="true" />
      <div
        ref={panel} role="dialog" aria-modal="true" aria-labelledby={titleId}
        className={`relative flex h-full w-full flex-col bg-surface shadow-xl ${wide ? 'sm:max-w-[560px]' : 'sm:max-w-[460px]'}`}
      >
        <header className="flex items-center justify-between gap-3 border-b border-line px-6 py-4">
          <h2 id={titleId} className="h-display m-0 text-xl font-semibold">{title}</h2>
          <button type="button" className="btn h-11 w-11 px-0" aria-label="Close" onClick={onClose}>
            <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </header>
        <div className="flex-1 overflow-y-auto px-6 py-5">{children}</div>
        {footer && <footer className="flex flex-wrap gap-3 border-t border-line px-6 py-4">{footer}</footer>}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- toasts (with optional Undo for 5 seconds)

interface Toast { id: number; message: string; undo?: () => void; tone?: 'info' | 'warn' }
interface ToastApi { show(message: string, options?: { undo?: () => void; tone?: 'info' | 'warn' }): void }
const ToastContext = createContext<ToastApi>({ show: () => {} });
export const useToast = () => useContext(ToastContext);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const nextId = useRef(1);
  const dismiss = useCallback((id: number) => setToasts((t) => t.filter((x) => x.id !== id)), []);
  const show = useCallback<ToastApi['show']>((message, options) => {
    const id = nextId.current++;
    setToasts((t) => [...t.slice(-2), { id, message, ...options }]);
    setTimeout(() => dismiss(id), options?.undo ? 5000 : 4000);
  }, [dismiss]);
  const value = useMemo(() => ({ show }), [show]);

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="pointer-events-none fixed inset-x-0 bottom-4 z-50 flex flex-col items-center gap-2 px-4" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`pointer-events-auto flex items-center gap-4 rounded-[10px] px-4 py-2 text-sm shadow-lg ${t.tone === 'warn' ? 'border border-warn-line bg-warn-soft text-warn' : 'bg-side text-white'}`}>
            <span>{t.message}</span>
            {t.undo && (
              <button type="button" className="min-h-11 cursor-pointer border-0 bg-transparent px-1 font-semibold text-badge underline"
                onClick={() => { t.undo?.(); dismiss(t.id); }}>Undo</button>
            )}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}
