import { useMemo, useState, type ReactNode } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { ApiError, download, errorMessage } from '../api/client';
import { useAccountMutations, useCategories, useCategoryMutations, useSettings } from '../api/hooks';
import type { Category, Theme } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { applyTheme } from '../components/AppLayout';
import { REMINDER_OFFSETS } from '../components/Reminders';
import { ErrorNote, Field, FormError, Spinner, useToast } from '../components/ui';
import { offsetLabel } from '../lib/dates';

function Section({ title, intro, children }: { title: string; intro?: string; children: ReactNode }) {
  return (
    <section className="card p-5 sm:p-6">
      <h2 className="h-display m-0 text-lg font-semibold">{title}</h2>
      {intro && <p className="mt-1 mb-0 text-sm text-muted">{intro}</p>}
      <div className="mt-4">{children}</div>
    </section>
  );
}

/** W-10 settings. */
export function SettingsPage() {
  return (
    <div className="flex max-w-[760px] flex-col gap-6">
      <h1 className="h-display m-0 text-[32px] font-bold">Settings</h1>
      <Profile />
      <Preferences />
      <Categories />
      <Password />
      <Data />
    </div>
  );
}

// ---------------------------------------------------------------- profile

const profileSchema = z.object({
  name: z.string().trim().min(1, 'Name is required.').max(100, 'Name must be at most 100 characters.'),
  email: z.string().min(1, 'Email is required.').email('Enter a valid email address.'),
});

function Profile() {
  const { user, setUser } = useAuth();
  const { profile } = useAccountMutations();
  const toast = useToast();
  const { register, handleSubmit, setError, formState: { errors, isDirty } } = useForm<z.infer<typeof profileSchema>>({
    resolver: zodResolver(profileSchema), values: { name: user?.name ?? '', email: user?.email ?? '' },
  });

  const submit = handleSubmit((v) => profile.mutate(v, {
    onSuccess: (u) => { setUser(u); toast.show('Profile saved'); },
    onError: (e) => { if (e instanceof ApiError && e.code === 'EMAIL_IN_USE') setError('email', { message: e.message }); },
  }));

  return (
    <Section title="Profile">
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        {profile.error && !errors.email && <FormError error={profile.error} />}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Name" error={errors.name?.message}>{(id) => <input id={id} className="input" autoComplete="name" {...register('name')} />}</Field>
          <Field label="Email" error={errors.email?.message}>{(id) => <input id={id} type="email" className="input" autoComplete="email" {...register('email')} />}</Field>
        </div>
        <div><button type="submit" className="btn btn-primary" disabled={!isDirty || profile.isPending}>Save profile</button></div>
      </form>
    </Section>
  );
}

// ---------------------------------------------------------------- preferences

function Preferences() {
  const settings = useSettings();
  const { settings: save } = useAccountMutations();
  const toast = useToast();
  const zones = useMemo<string[]>(() => {
    try { return (Intl as unknown as { supportedValuesOf(k: string): string[] }).supportedValuesOf('timeZone'); }
    catch { return []; }
  }, []);
  const s = settings.data;
  const change = (patch: Parameters<typeof save.mutate>[0]) => save.mutate(patch, {
    onSuccess: (next) => { applyTheme(next.theme); toast.show('Saved'); },
    onError: (e) => toast.show(errorMessage(e), { tone: 'warn' }),
  });

  return (
    <Section title="Preferences" intro="Changes here save straight away.">
      {settings.isLoading && <Spinner />}
      {settings.error && <ErrorNote error={settings.error} retry={() => void settings.refetch()} />}
      {s && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Theme">{(id) => (
            <select id={id} className="input" value={s.theme} onChange={(e) => change({ theme: e.target.value as Theme })}>
              <option value="SYSTEM">Match my device</option><option value="LIGHT">Light</option><option value="DARK">Dark</option>
            </select>
          )}</Field>
          <Field label="Timezone" hint="Decides what counts as today on your dashboard.">{(id) => (
            <select id={id} className="input" value={s.timezone} onChange={(e) => change({ timezone: e.target.value })}>
              {!zones.includes(s.timezone) && <option value={s.timezone}>{s.timezone}</option>}
              {zones.map((z) => <option key={z} value={z}>{z}</option>)}
            </select>
          )}</Field>
          <Field label="Default reminder">{(id) => (
            <select id={id} className="input" value={s.defaultReminderMinutes} onChange={(e) => change({ defaultReminderMinutes: Number(e.target.value) })}>
              {[...new Set([...REMINDER_OFFSETS, s.defaultReminderMinutes])].sort((a, b) => a - b).map((m) => <option key={m} value={m}>{offsetLabel(m)}</option>)}
            </select>
          )}</Field>
          <label className="flex min-h-11 items-center gap-3 self-end text-[15px]">
            <input type="checkbox" className="h-5 w-5" checked={s.emailEnabled} onChange={(e) => change({ emailEnabled: e.target.checked })} />
            Also email my reminders
          </label>
        </div>
      )}
    </Section>
  );
}

// ---------------------------------------------------------------- categories

function Categories() {
  const categories = useCategories();
  const { create, update, remove } = useCategoryMutations();
  const [name, setName] = useState('');
  const add = () => { const n = name.trim(); if (n) create.mutate({ name: n }, { onSuccess: () => setName('') }); };

  return (
    <Section title="Task categories" intro="Deleting a category keeps its tasks; they just lose the label.">
      <FormError error={create.error ?? update.error ?? remove.error} />
      <ul className="m-0 mt-2 list-none p-0">
        {categories.data?.map((c) => <CategoryRow key={c.id} category={c} onRename={(n) => update.mutate({ id: c.id, name: n })} onDelete={() => remove.mutate(c.id)} />)}
      </ul>
      <div className="mt-2 flex gap-2">
        <input className="input" aria-label="New category name" placeholder="New category" maxLength={50} value={name}
          onChange={(e) => setName(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); add(); } }} />
        <button type="button" className="btn" disabled={create.isPending} onClick={add}>Add</button>
      </div>
    </Section>
  );
}

function CategoryRow({ category, onRename, onDelete }: { category: Category; onRename: (name: string) => void; onDelete: () => void }) {
  const [name, setName] = useState(category.name);
  const changed = name.trim() !== category.name && name.trim() !== '';
  return (
    <li className="flex min-h-12 items-center gap-2 py-1">
      <input className="input" aria-label={`Name of category ${category.name}`} maxLength={50} value={name} onChange={(e) => setName(e.target.value)} />
      <button type="button" className="btn" disabled={!changed} onClick={() => onRename(name.trim())}>Rename</button>
      <button type="button" className="btn btn-danger" aria-label={`Delete category ${category.name}`}
        onClick={() => { if (window.confirm(`Delete the category "${category.name}"?`)) onDelete(); }}>Delete</button>
    </li>
  );
}

// ---------------------------------------------------------------- password

const passwordSchema = z.object({
  currentPassword: z.string().min(1, 'Current password is required.'),
  newPassword: z.string().min(10, 'Use at least 10 characters.'),
  confirm: z.string(),
}).refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'The passwords do not match.' });

function Password() {
  const { password } = useAccountMutations();
  const { forget } = useAuth();
  const navigate = useNavigate();
  const { register, handleSubmit, setError, formState: { errors } } = useForm<z.infer<typeof passwordSchema>>({ resolver: zodResolver(passwordSchema) });

  const submit = handleSubmit((v) => password.mutate({ currentPassword: v.currentPassword, newPassword: v.newPassword }, {
    onSuccess: () => {
      // Changing the password signs out every session (BR-19), including this one.
      forget();
      navigate('/login', { replace: true, state: { notice: 'Password changed. Sign in with your new password.' } });
    },
    onError: (e) => {
      if (e instanceof ApiError) for (const d of e.details) {
        if (d.field === 'currentPassword' || d.field === 'newPassword') setError(d.field, { message: d.message });
      }
    },
  }));

  return (
    <Section title="Password" intro="Changing your password signs you out everywhere, including here.">
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        {password.error && !errors.currentPassword && !errors.newPassword && <FormError error={password.error} />}
        <Field label="Current password" error={errors.currentPassword?.message}>{(id) => (
          <input id={id} type="password" autoComplete="current-password" className="input sm:max-w-sm" {...register('currentPassword')} />
        )}</Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="New password" error={errors.newPassword?.message} hint="At least 10 characters.">{(id) => (
            <input id={id} type="password" autoComplete="new-password" className="input" {...register('newPassword')} />
          )}</Field>
          <Field label="Repeat the new password" error={errors.confirm?.message}>{(id) => (
            <input id={id} type="password" autoComplete="new-password" className="input" {...register('confirm')} />
          )}</Field>
        </div>
        <div><button type="submit" className="btn btn-primary" disabled={password.isPending}>Change password</button></div>
      </form>
    </Section>
  );
}

// ---------------------------------------------------------------- export and delete

function Data() {
  const { remove } = useAccountMutations();
  const { forget } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [exporting, setExporting] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [pw, setPw] = useState('');

  async function exportData() {
    setExporting(true);
    try { await download('/users/me/export', 'dailylife-export.json'); }
    catch (e) { toast.show(errorMessage(e), { tone: 'warn' }); }
    finally { setExporting(false); }
  }

  const del = () => remove.mutate(pw, {
    onSuccess: () => {
      forget();
      navigate('/login', { replace: true, state: { notice: 'Your account is scheduled for deletion. Check your email for a link to restore it within 30 days.' } });
    },
  });

  return (
    <Section title="Your data">
      <div className="flex flex-col gap-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <p className="m-0 max-w-md text-sm text-muted">Download everything you have stored in DailyLife as one file.</p>
          <button type="button" className="btn" disabled={exporting} onClick={() => void exportData()}>{exporting ? 'Preparing' : 'Export my data'}</button>
        </div>
        <div className="border-t border-line pt-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <p className="m-0 max-w-md text-sm text-muted">
              Deleting your account signs you out and removes everything after 30 days. Until then, the link we email you restores it.
            </p>
            {!confirming && <button type="button" className="btn btn-danger" onClick={() => setConfirming(true)}>Delete my account</button>}
          </div>
          {confirming && (
            <form className="mt-4 flex flex-col gap-3 rounded-[10px] border border-warn-line bg-warn-soft p-4"
              onSubmit={(e) => { e.preventDefault(); del(); }}>
              <FormError error={remove.error} />
              <Field label="Enter your password to confirm">{(id) => (
                <input id={id} type="password" autoComplete="current-password" className="input sm:max-w-sm" value={pw} onChange={(e) => setPw(e.target.value)} autoFocus />
              )}</Field>
              <div className="flex flex-wrap gap-3">
                <button type="submit" className="btn btn-danger" disabled={!pw || remove.isPending}>Delete my account</button>
                <button type="button" className="btn" onClick={() => { setConfirming(false); setPw(''); }}>Keep my account</button>
              </div>
            </form>
          )}
        </div>
      </div>
    </Section>
  );
}
