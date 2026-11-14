import { useEffect, useRef, useState, type ReactNode } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useForm, type FieldValues, type Path, type UseFormSetError } from 'react-hook-form';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { z } from 'zod';
import { api, ApiError, errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Field } from '../components/ui';

function Shell({ title, intro, children, footer }: { title: string; intro?: string; children: ReactNode; footer?: ReactNode }) {
  return (
    <div className="flex min-h-full items-center justify-center bg-bg p-4">
      <div className="w-full max-w-[420px]">
        <div className="mb-6 flex items-center justify-center gap-2.5">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary" aria-hidden="true">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5" /></svg>
          </span>
          <span className="h-display text-2xl font-bold">DailyLife</span>
        </div>
        <div className="card p-6 sm:p-8">
          <h1 className="h-display m-0 text-2xl font-bold">{title}</h1>
          {intro && <p className="mt-2 mb-0 text-sm text-muted">{intro}</p>}
          <div className="mt-6">{children}</div>
        </div>
        {footer && <p className="mt-4 text-center text-sm text-muted">{footer}</p>}
      </div>
    </div>
  );
}

function Notice({ tone = 'warn', children }: { tone?: 'warn' | 'info'; children: ReactNode }) {
  return (
    <div role={tone === 'warn' ? 'alert' : 'status'}
      className={`mb-4 rounded-[10px] border px-4 py-3 text-sm ${tone === 'warn' ? 'border-warn-line bg-warn-soft text-warn' : 'border-accent-line bg-accent-soft text-accent-ink'}`}>
      {children}
    </div>
  );
}

/** Copies the API's field messages onto the form; returns the general message when there are none. */
function applyApiError<T extends FieldValues>(e: unknown, setError: UseFormSetError<T>, fields: Path<T>[]): string | null {
  if (e instanceof ApiError) {
    let matched = false;
    for (const d of e.details) {
      if ((fields as string[]).includes(d.field)) { setError(d.field as Path<T>, { message: d.message }); matched = true; }
    }
    if (matched) return null;
  }
  return errorMessage(e);
}

const password = z.string().min(10, 'Use at least 10 characters.');
const linkClass = 'font-medium text-accent';

// ---------------------------------------------------------------- W-02 sign in

const loginSchema = z.object({
  email: z.string().min(1, 'Email is required.').email('Enter a valid email address.'),
  password: z.string().min(1, 'Password is required.'),
});

export function Login() {
  const { login, expired } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [failure, setFailure] = useState<string | null>(null);
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<z.infer<typeof loginSchema>>({ resolver: zodResolver(loginSchema) });
  const state = location.state as { from?: string; notice?: string } | null;

  const submit = handleSubmit(async (v) => {
    setFailure(null);
    try {
      await login(v.email, v.password);
      navigate(state?.from ?? '/', { replace: true });
    } catch (e) { setFailure(errorMessage(e)); }
  });

  return (
    <Shell title="Sign in" footer={<>New here? <Link className={linkClass} to="/register">Create an account</Link></>}>
      {expired && !failure && <Notice tone="info">Your session ended. Please sign in again.</Notice>}
      {state?.notice && !failure && <Notice tone="info">{state.notice}</Notice>}
      {failure && <Notice>{failure}</Notice>}
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        <Field label="Email" error={errors.email?.message}>{(id) => (
          <input id={id} type="email" autoComplete="email" className="input" {...register('email')} />
        )}</Field>
        <Field label="Password" error={errors.password?.message}>{(id) => (
          <input id={id} type="password" autoComplete="current-password" className="input" {...register('password')} />
        )}</Field>
        <button type="submit" className="btn btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Signing in' : 'Sign in'}</button>
        <Link className={`${linkClass} text-center text-sm`} to="/forgot-password">Forgot your password?</Link>
      </form>
    </Shell>
  );
}

// ---------------------------------------------------------------- W-01 register

const registerSchema = z.object({
  name: z.string().trim().min(1, 'Name is required.').max(100, 'Name must be at most 100 characters.'),
  email: z.string().min(1, 'Email is required.').email('Enter a valid email address.'),
  password,
});

export function Register() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [failure, setFailure] = useState<string | null>(null);
  const { register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm<z.infer<typeof registerSchema>>({ resolver: zodResolver(registerSchema) });

  const submit = handleSubmit(async (v) => {
    setFailure(null);
    try {
      const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;
      await api('/auth/register', { method: 'POST', auth: false, body: { ...v, timezone } });
      await login(v.email, v.password);
      navigate('/', { replace: true });
    } catch (e) {
      if (e instanceof ApiError && e.code === 'EMAIL_IN_USE') setError('email', { message: e.message });
      else setFailure(applyApiError(e, setError, ['name', 'email', 'password']));
    }
  });

  return (
    <Shell title="Create your account" intro="Tasks, calendar, notes and reminders in one place."
      footer={<>Already have an account? <Link className={linkClass} to="/login">Sign in</Link></>}>
      {failure && <Notice>{failure}</Notice>}
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        <Field label="Name" error={errors.name?.message}>{(id) => (
          <input id={id} autoComplete="name" className="input" {...register('name')} />
        )}</Field>
        <Field label="Email" error={errors.email?.message}>{(id) => (
          <input id={id} type="email" autoComplete="email" className="input" {...register('email')} />
        )}</Field>
        <Field label="Password" error={errors.password?.message} hint="At least 10 characters. A few unrelated words work well.">{(id) => (
          <input id={id} type="password" autoComplete="new-password" className="input" {...register('password')} />
        )}</Field>
        <button type="submit" className="btn btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Creating account' : 'Create account'}</button>
      </form>
    </Shell>
  );
}

// ---------------------------------------------------------------- W-02 forgot and reset

const forgotSchema = z.object({ email: z.string().min(1, 'Email is required.').email('Enter a valid email address.') });

export function ForgotPassword() {
  const [sent, setSent] = useState(false);
  const [failure, setFailure] = useState<string | null>(null);
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<z.infer<typeof forgotSchema>>({ resolver: zodResolver(forgotSchema) });

  const submit = handleSubmit(async (v) => {
    setFailure(null);
    try { await api('/auth/forgot-password', { method: 'POST', auth: false, body: v }); setSent(true); }
    catch (e) { setFailure(errorMessage(e)); }
  });

  return (
    <Shell title="Reset your password" intro="Enter your email and we will send a link to choose a new password."
      footer={<Link className={linkClass} to="/login">Back to sign in</Link>}>
      {sent
        ? <Notice tone="info">If an account exists for that email, a reset link is on its way. It works once and expires in 30 minutes.</Notice>
        : (
          <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
            {failure && <Notice>{failure}</Notice>}
            <Field label="Email" error={errors.email?.message}>{(id) => (
              <input id={id} type="email" autoComplete="email" className="input" {...register('email')} />
            )}</Field>
            <button type="submit" className="btn btn-primary" disabled={isSubmitting}>Send reset link</button>
          </form>
        )}
    </Shell>
  );
}

const resetSchema = z.object({ password, confirm: z.string() })
  .refine((v) => v.password === v.confirm, { path: ['confirm'], message: 'The passwords do not match.' });

export function ResetPassword() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const token = params.get('token') ?? '';
  const [failure, setFailure] = useState<string | null>(token ? null : 'This reset link is incomplete. Request a new one.');
  const { register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm<z.infer<typeof resetSchema>>({ resolver: zodResolver(resetSchema) });

  const submit = handleSubmit(async (v) => {
    setFailure(null);
    try {
      await api('/auth/reset-password', { method: 'POST', auth: false, body: { token, password: v.password } });
      navigate('/login', { replace: true, state: { notice: 'Password changed. Sign in with your new password.' } });
    } catch (e) { setFailure(applyApiError(e, setError, ['password'])); }
  });

  return (
    <Shell title="Choose a new password" footer={<Link className={linkClass} to="/forgot-password">Request a new link</Link>}>
      {failure && <Notice>{failure}</Notice>}
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        <Field label="New password" error={errors.password?.message} hint="At least 10 characters.">{(id) => (
          <input id={id} type="password" autoComplete="new-password" className="input" {...register('password')} />
        )}</Field>
        <Field label="Repeat the password" error={errors.confirm?.message}>{(id) => (
          <input id={id} type="password" autoComplete="new-password" className="input" {...register('confirm')} />
        )}</Field>
        <button type="submit" className="btn btn-primary" disabled={isSubmitting || !token}>Change password</button>
      </form>
    </Shell>
  );
}

// ---------------------------------------------------------------- restore a deleted account (spec 8.4)

export function RestoreAccount() {
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const [state, setState] = useState<{ status: 'working' | 'done' | 'failed'; message?: string }>({ status: 'working' });
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return; // the link is single-use: never send it twice
    started.current = true;
    if (!token) { setState({ status: 'failed', message: 'This restore link is incomplete.' }); return; }
    api<{ message: string }>('/auth/restore-account', { method: 'POST', auth: false, body: { token } })
      .then((r) => setState({ status: 'done', message: r.message }))
      .catch((e) => setState({ status: 'failed', message: errorMessage(e) }));
  }, [token]);

  return (
    <Shell title="Restore your account" footer={<Link className={linkClass} to="/login">Go to sign in</Link>}>
      {state.status === 'working' && <p className="m-0 text-sm text-muted" role="status">Restoring your account.</p>}
      {state.status === 'done' && <Notice tone="info">{state.message}</Notice>}
      {state.status === 'failed' && <Notice>{state.message}</Notice>}
    </Shell>
  );
}
