import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query';
import { api } from './client';
import type {
  AppNotification, CalendarEvent, Category, CompleteTaskResponse, Dashboard, DayPlan, EventInput, Goal, GoalStatus, Habit,
  InboxItem, Note, Page, Reminder, Responsibility, ResponsibilityInput, Settings, Task, TaskInput, User, WeeklyReview,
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
  const done = () => refresh(qc, 'tasks', 'dashboard', 'reminders', 'goals', 'responsibilities', 'review', 'planner');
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
  const done = () => refresh(qc, 'events', 'dashboard', 'reminders', 'planner', 'review');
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

// ---------------------------------------------------------------- goals

export function useGoals() {
  return useQuery({ queryKey: ['goals'], queryFn: () => api<Goal[]>('/goals') });
}

export function useGoalMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'goals', 'tasks', 'dashboard', 'review');
  type Body = { title?: string; description?: string; targetDate?: string; clearTargetDate?: boolean; status?: GoalStatus };
  return {
    create: useMutation({ mutationFn: (body: Body) => api<Goal>('/goals', { method: 'POST', body }), onSuccess: done }),
    update: useMutation({
      mutationFn: ({ id, ...body }: Body & { id: string }) => api<Goal>(`/goals/${id}`, { method: 'PATCH', body }),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: (id: string) => api(`/goals/${id}`, { method: 'DELETE' }), onSuccess: done }),
    addMilestone: useMutation({
      mutationFn: ({ id, title }: { id: string; title: string }) => api<Goal>(`/goals/${id}/milestones`, { method: 'POST', body: { title } }),
      onSuccess: done,
    }),
    setMilestone: useMutation({
      mutationFn: ({ id, milestoneId, done: isDone }: { id: string; milestoneId: string; done: boolean }) =>
        api<Goal>(`/goals/${id}/milestones/${milestoneId}`, { method: 'PATCH', body: { done: isDone } }),
      onSuccess: done,
    }),
    removeMilestone: useMutation({
      mutationFn: ({ id, milestoneId }: { id: string; milestoneId: string }) =>
        api<Goal>(`/goals/${id}/milestones/${milestoneId}`, { method: 'DELETE' }),
      onSuccess: done,
    }),
    addTask: useMutation({
      mutationFn: ({ id, title }: { id: string; title: string }) => api<Goal>(`/goals/${id}/tasks`, { method: 'POST', body: { title } }),
      onSuccess: done,
    }),
    linkTask: useMutation({
      mutationFn: ({ id, taskId }: { id: string; taskId: string }) => api<Goal>(`/goals/${id}/tasks/${taskId}`, { method: 'PUT' }),
      onSuccess: done,
    }),
    unlinkTask: useMutation({
      mutationFn: ({ id, taskId }: { id: string; taskId: string }) => api<Goal>(`/goals/${id}/tasks/${taskId}`, { method: 'DELETE' }),
      onSuccess: done,
    }),
  };
}

// ---------------------------------------------------------------- habits

export function useHabits(includeArchived = false) {
  return useQuery({
    queryKey: ['habits', includeArchived],
    queryFn: () => api<Habit[]>('/habits', { query: { archived: includeArchived } }),
  });
}

export function useHabitMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'habits', 'review');
  type Body = { name?: string; frequency?: 'DAILY' | 'WEEKLY'; targetPerWeek?: number; archived?: boolean };
  return {
    create: useMutation({ mutationFn: (body: Body) => api<Habit>('/habits', { method: 'POST', body }), onSuccess: done }),
    update: useMutation({
      mutationFn: ({ id, ...body }: Body & { id: string }) => api<Habit>(`/habits/${id}`, { method: 'PATCH', body }),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: (id: string) => api(`/habits/${id}`, { method: 'DELETE' }), onSuccess: done }),
    check: useMutation({
      mutationFn: ({ id, date, done: isDone }: { id: string; date: string; done: boolean }) =>
        api<Habit>(`/habits/${id}/logs/${date}`, { method: isDone ? 'PUT' : 'DELETE' }),
      onSuccess: done,
    }),
  };
}

// ---------------------------------------------------------------- inbox

export function useInbox() {
  return useQuery({ queryKey: ['inbox'], queryFn: () => api<InboxItem[]>('/inbox') });
}

export function useInboxMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'inbox', 'tasks', 'events', 'notes', 'dashboard', 'review');
  return {
    capture: useMutation({ mutationFn: (text: string) => api<InboxItem>('/inbox', { method: 'POST', body: { text } }), onSuccess: done }),
    remove: useMutation({ mutationFn: (id: string) => api(`/inbox/${id}`, { method: 'DELETE' }), onSuccess: done }),
    convert: useMutation({
      mutationFn: ({ id, ...body }: { id: string; type: 'TASK' | 'EVENT' | 'NOTE'; dueAt?: string; startAt?: string; endAt?: string }) =>
        api<InboxItem>(`/inbox/${id}/convert`, { method: 'POST', body }),
      onSuccess: done,
    }),
  };
}

// ---------------------------------------------------------------- responsibilities

export function useResponsibilities() {
  return useQuery({ queryKey: ['responsibilities'], queryFn: () => api<Responsibility[]>('/responsibilities') });
}

export function useResponsibilityMutations() {
  const qc = useQueryClient();
  const done = () => refresh(qc, 'responsibilities', 'tasks', 'dashboard', 'reminders', 'review');
  return {
    create: useMutation({
      mutationFn: (body: ResponsibilityInput) => api<Responsibility>('/responsibilities', { method: 'POST', body }),
      onSuccess: done,
    }),
    update: useMutation({
      mutationFn: ({ id, ...body }: ResponsibilityInput & { id: string }) =>
        api<Responsibility>(`/responsibilities/${id}`, { method: 'PATCH', body }),
      onSuccess: done,
    }),
    done: useMutation({
      mutationFn: (id: string) => api<Responsibility>(`/responsibilities/${id}/done`, { method: 'POST' }),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: (id: string) => api(`/responsibilities/${id}`, { method: 'DELETE' }), onSuccess: done }),
  };
}

// ---------------------------------------------------------------- planner and weekly review

export function useDayPlan(enabled: boolean) {
  return useQuery({ queryKey: ['planner', 'day'], queryFn: () => api<DayPlan>('/planner/day'), enabled, staleTime: 0 });
}

export function useAcceptPlan() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (blocks: { taskId: string; startAt: string; endAt: string }[]) =>
      api<CalendarEvent[]>('/planner/day/accept', { method: 'POST', body: { blocks } }),
    onSuccess: () => refresh(qc, 'events', 'dashboard', 'planner', 'review'),
  });
}

export function useWeeklyReview(date?: string) {
  return useQuery({ queryKey: ['review', date ?? 'current'], queryFn: () => api<WeeklyReview>('/review/weekly', { query: { date } }) });
}
