import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query';
import { api } from './client';
import type {
  AppNotification, CalendarEvent, Category, CompleteTaskResponse, Dashboard, EventInput, Note, Page, Reminder,
  Settings, Task, TaskInput, User,
} from './types';

// Anything that changes tasks, events or reminders can change the dashboard and each other's lists,
// so mutations simply mark the related groups stale.
function refresh(qc: QueryClient, ...groups: string[]) {
  for (const g of groups) void qc.invalidateQueries({ queryKey: [g] });
}

// ---------------------------------------------------------------- dashboard

export function useDashboard() {
  return useQuery({ queryKey: ['dashboard'], queryFn: () => api<Dashboard>('/dashboard/today') });
}

// ---------------------------------------------------------------- tasks

export interface TaskQuery {
  status?: string; priority?: string; categoryId?: string; q?: string; overdue?: boolean;
  dueFrom?: string; dueTo?: string; sort?: string;
}

export function useTasks(query: TaskQuery, enabled = true) {
  return useQuery({
    queryKey: ['tasks', 'list', query],
    queryFn: () => api<Page<Task>>('/tasks', { query: { ...query, size: 100 } }),
    enabled,
  });
}

export function useTask(id?: string) {
  return useQuery({ queryKey: ['tasks', 'one', id], queryFn: () => api<Task>(`/tasks/${id}`), enabled: !!id });
}

export function useCategories() {
  return useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/task-categories') });
}

export function useTaskMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'tasks', 'dashboard', 'reminders');
  return {
    create: useMutation({
      mutationFn: (v: TaskInput & { parentId?: string }) => {
        const { parentId, ...body } = v;
        return api<Task>(parentId ? `/tasks/${parentId}/subtasks` : '/tasks', { method: 'POST', body });
      },
      onSuccess: done,
    }),
    update: useMutation({
      mutationFn: ({ id, ...body }: TaskInput & { id: string }) => api<Task>(`/tasks/${id}`, { method: 'PATCH', body }),
      onSuccess: done,
    }),
    complete: useMutation({
      mutationFn: ({ id, force }: { id: string; force?: boolean }) =>
        api<CompleteTaskResponse>(`/tasks/${id}/complete`, { method: 'POST', query: { force } }),
      onSuccess: done,
    }),
    reopen: useMutation({
      mutationFn: (id: string) => api<Task>(`/tasks/${id}/reopen`, { method: 'POST' }),
      onSuccess: done,
    }),
    skip: useMutation({
      mutationFn: (id: string) => api<CompleteTaskResponse>(`/tasks/${id}/skip`, { method: 'POST' }),
      onSuccess: done,
    }),
    remove: useMutation({
      mutationFn: ({ id, scope }: { id: string; scope?: 'occurrence' | 'series' }) =>
        api(`/tasks/${id}`, { method: 'DELETE', query: { scope } }),
      onSuccess: done,
    }),
  };
}

export function useCategoryMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'categories', 'tasks');
  return {
    create: useMutation({
      mutationFn: (body: { name: string; color?: string }) => api<Category>('/task-categories', { method: 'POST', body }),
      onSuccess: done,
    }),
    update: useMutation({
      mutationFn: ({ id, ...body }: { id: string; name?: string; color?: string }) =>
        api<Category>(`/task-categories/${id}`, { method: 'PATCH', body }),
      onSuccess: done,
    }),
    remove: useMutation({
      mutationFn: (id: string) => api(`/task-categories/${id}`, { method: 'DELETE' }),
      onSuccess: done,
    }),
  };
}

// ---------------------------------------------------------------- calendar

export function useEvents(from: string, to: string) {
  return useQuery({
    queryKey: ['events', 'range', from, to],
    queryFn: () => api<CalendarEvent[]>('/events', { query: { from, to } }),
  });
}

export function useEvent(id?: string) {
  return useQuery({ queryKey: ['events', 'one', id], queryFn: () => api<CalendarEvent>(`/events/${id}`), enabled: !!id });
}

export function useLinkedTasks(eventId?: string) {
  return useQuery({
    queryKey: ['events', 'tasks', eventId],
    queryFn: () => api<Task[]>(`/events/${eventId}/tasks`),
    enabled: !!eventId,
  });
}

export function useTaskEvents(taskId?: string) {
  return useQuery({
    queryKey: ['events', 'forTask', taskId],
    queryFn: () => api<CalendarEvent[]>(`/tasks/${taskId}/events`),
    enabled: !!taskId,
  });
}

export type EventScope = { scope?: 'this' | 'all'; occurrence?: string };

export function useEventMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'events', 'dashboard', 'reminders');
  return {
    create: useMutation({
      mutationFn: (body: EventInput) => api<CalendarEvent>('/events', { method: 'POST', body }),
      onSuccess: done,
    }),
    update: useMutation({
      mutationFn: ({ id, scope, occurrence, ...body }: EventInput & EventScope & { id: string }) =>
        api<CalendarEvent>(`/events/${id}`, { method: 'PATCH', body, query: { scope, occurrence } }),
      onSuccess: done,
    }),
    remove: useMutation({
      mutationFn: ({ id, scope, occurrence }: EventScope & { id: string }) =>
        api(`/events/${id}`, { method: 'DELETE', query: { scope, occurrence } }),
      onSuccess: done,
    }),
    link: useMutation({
      mutationFn: ({ id, taskId }: { id: string; taskId: string }) => api(`/events/${id}/tasks/${taskId}`, { method: 'PUT' }),
      onSuccess: done,
    }),
    unlink: useMutation({
      mutationFn: ({ id, taskId }: { id: string; taskId: string }) => api(`/events/${id}/tasks/${taskId}`, { method: 'DELETE' }),
      onSuccess: done,
    }),
  };
}

// ---------------------------------------------------------------- notes

export function useNotes(q: string) {
  return useQuery({
    queryKey: ['notes', 'list', q],
    queryFn: () => api<Page<Note>>('/notes', { query: { q, size: 100 } }),
  });
}

export function useNoteMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'notes', 'dashboard');
  type Body = { title?: string; content?: string; pinned?: boolean };
  return {
    create: useMutation({ mutationFn: (body: Body) => api<Note>('/notes', { method: 'POST', body }), onSuccess: done }),
    update: useMutation({
      mutationFn: ({ id, ...body }: Body & { id: string }) => api<Note>(`/notes/${id}`, { method: 'PATCH', body }),
      onSuccess: done,
    }),
    pin: useMutation({
      mutationFn: ({ id, pinned }: { id: string; pinned: boolean }) =>
        api<Note>(`/notes/${id}/pin`, { method: 'PATCH', body: { pinned } }),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: (id: string) => api(`/notes/${id}`, { method: 'DELETE' }), onSuccess: done }),
  };
}

// ---------------------------------------------------------------- reminders and notifications

export function useReminders(target: { taskId?: string; eventId?: string }) {
  return useQuery({
    queryKey: ['reminders', target],
    queryFn: () => api<Reminder[]>('/reminders', { query: target }),
    enabled: !!(target.taskId || target.eventId),
  });
}

export function useReminderMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'reminders', 'dashboard');
  return {
    create: useMutation({
      mutationFn: (body: { taskId?: string; eventId?: string; offsetMinutes?: number; remindAt?: string }) =>
        api<Reminder>('/reminders', { method: 'POST', body }),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: (id: string) => api(`/reminders/${id}`, { method: 'DELETE' }), onSuccess: done }),
  };
}

export function useNotifications(unreadOnly: boolean) {
  return useQuery({
    queryKey: ['notifications', 'list', unreadOnly],
    queryFn: () => api<Page<AppNotification>>('/notifications', { query: { unread: unreadOnly, size: 50 } }),
  });
}

export function useUnreadCount() {
  return useQuery({
    queryKey: ['notifications', 'unread'],
    queryFn: () => api<{ unread: number }>('/notifications/unread-count'),
    refetchInterval: 60_000,
  });
}

export function useNotificationMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'notifications');
  return {
    read: useMutation({
      mutationFn: (id: string) => api<AppNotification>(`/notifications/${id}/read`, { method: 'POST' }),
      onSuccess: done,
    }),
    readAll: useMutation({
      mutationFn: () => api<{ marked: number }>('/notifications/read-all', { method: 'POST' }),
      onSuccess: done,
    }),
  };
}

// ---------------------------------------------------------------- profile and settings

export function useSettings(enabled = true) {
  return useQuery({ queryKey: ['settings'], queryFn: () => api<Settings>('/users/me/settings'), enabled });
}

export function useAccountMutations() {
  const qc = useQueryClient();
  return {
    profile: useMutation({
      mutationFn: (body: { name?: string; email?: string }) => api<User>('/users/me', { method: 'PATCH', body }),
    }),
    settings: useMutation({
      mutationFn: (body: Partial<Settings>) => api<Settings>('/users/me/settings', { method: 'PATCH', body }),
      onSuccess: (s) => { qc.setQueryData(['settings'], s); refresh(qc, 'dashboard'); },
    }),
    password: useMutation({
      mutationFn: (body: { currentPassword: string; newPassword: string }) =>
        api('/users/me/password', { method: 'POST', body }),
    }),
    remove: useMutation({
      mutationFn: (password: string) => api('/users/me', { method: 'DELETE', body: { password } }),
    }),
  };
}
