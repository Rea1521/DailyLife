// Shapes returned by the DailyLife API (spec section 12). Instants are ISO-8601 strings in UTC.

export interface User { id: string; name: string; email: string; timezone: string; createdAt: string }
export interface TokenResponse { accessToken: string; tokenType: string; expiresIn: number; refreshToken?: string; user: User }
export type Theme = 'LIGHT' | 'DARK' | 'SYSTEM';
export interface Settings {
  timezone: string; theme: Theme; pushEnabled: boolean; emailEnabled: boolean; defaultReminderMinutes: number;
}

export type Priority = 'LOW' | 'MEDIUM' | 'HIGH';
export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export interface Task {
  id: string; title: string; description?: string; priority: Priority; status: TaskStatus;
  dueAt?: string; overdue: boolean; completedAt?: string; categoryId?: string; parentTaskId?: string;
  rrule?: string; seriesId?: string; skipped?: boolean; subtasks?: Task[]; createdAt: string; updatedAt: string;
  goalId?: string; estimatedMinutes?: number;
}
export interface TaskInput {
  title?: string; description?: string; priority?: Priority; status?: TaskStatus; dueAt?: string;
  categoryId?: string; rrule?: string; clearDueAt?: boolean; clearCategory?: boolean; clearRrule?: boolean;
  estimatedMinutes?: number;
}
export interface CompleteTaskResponse { task: Task; nextOccurrence?: Task }
export interface Category { id: string; name: string; color?: string }

export interface EventConflict { id: string; occurrenceStart?: string; title: string; startAt: string; endAt: string }
export interface CalendarEvent {
  id: string; occurrenceStart?: string; title: string; description?: string; location?: string;
  startAt: string; endAt: string; allDay: boolean; timezone: string; rrule?: string; recurring: boolean;
  linkedTaskIds?: string[]; conflicts?: EventConflict[];
}
export interface EventInput {
  title?: string; description?: string; location?: string; startAt?: string; endAt?: string;
  allDay?: boolean; rrule?: string; clearRrule?: boolean;
}

export interface Note { id: string; title?: string; content?: string; pinned: boolean; createdAt: string; updatedAt: string }

export type ReminderStatus = 'PENDING' | 'SENDING' | 'SENT' | 'FAILED' | 'MISSED' | 'CANCELLED';
export interface Reminder {
  id: string; taskId?: string; eventId?: string; title?: string; offsetMinutes?: number;
  remindAt: string; occurrenceStart?: string; status: ReminderStatus;
}
export interface AppNotification {
  id: string; title: string; body?: string; linkType?: 'TASK' | 'EVENT'; linkId?: string; read: boolean; createdAt: string;
}

export interface Page<T> { items: T[]; page: number; size: number; totalItems: number }

export interface Dashboard {
  date: string; timezone: string;
  tasks?: { dueToday: number; completedToday: number; remainingToday: number; overdue: number };
  todayTasks?: Task[]; overdueTasks?: Task[]; upcomingEvents?: CalendarEvent[];
  upcomingReminders?: Reminder[]; pinnedNotes?: Note[];
  partial: boolean; unavailable: string[];
}

// ---------------------------------------------------------------- goals, habits, inbox, responsibilities, planner, review

export interface Milestone { id: string; title: string; done: boolean; doneAt?: string }
export type GoalStatus = 'ACTIVE' | 'ACHIEVED' | 'ARCHIVED';
export interface Goal {
  id: string; title: string; description?: string; targetDate?: string; status: GoalStatus;
  progress: number; stepsDone: number; stepsTotal: number; milestones: Milestone[]; tasks: Task[];
  createdAt: string; updatedAt: string;
}

export interface Habit {
  id: string; name: string; frequency: 'DAILY' | 'WEEKLY'; targetPerWeek: number; archived: boolean;
  doneToday: boolean; weekCount: number; currentStreak: number; bestStreak: number; streakUnit: 'days' | 'weeks';
  /** yyyy-MM-dd in the user's timezone */
  today: string; recentDates: string[];
}

export interface InboxItem {
  id: string; text: string; createdAt: string; processedAt?: string; convertedType?: 'TASK' | 'EVENT' | 'NOTE'; convertedId?: string;
}

export type ResponsibilityCategory = 'HOUSING' | 'UTILITIES' | 'TRANSPORT' | 'INSURANCE' | 'HEALTH' | 'SUBSCRIPTION' | 'OTHER';
export interface Responsibility {
  id: string; name: string; category: ResponsibilityCategory; amount?: number; notes?: string; taskId?: string;
  nextDueAt?: string; overdue: boolean; rrule?: string; lastDoneAt?: string;
  history: { dueAt?: string; closedAt: string; skipped: boolean }[];
}
export interface ResponsibilityInput {
  name?: string; category?: ResponsibilityCategory; amount?: number; clearAmount?: boolean; notes?: string;
  dueAt?: string; rrule?: string; clearRrule?: boolean; reminderDaysBefore?: number;
}

export interface PlanBlock {
  taskId: string; title: string; priority: Priority; startAt: string; endAt: string; dueAt?: string; overdue: boolean; late: boolean;
}
export interface DayPlan {
  date: string; windowStart: string; windowEnd: string; blocks: PlanBlock[];
  unscheduled: { taskId: string; title: string; minutes: number }[];
}

export interface WeeklyReview {
  weekStart: string; weekEnd: string; currentWeek: boolean; completedCount: number; previousWeekCompletedCount: number;
  completedByDay: number[]; completed: Task[]; slipped: Task[]; upcoming: Task[]; eventCount: number;
  nextWeekEvents: CalendarEvent[]; habits: Habit[]; goals: Goal[]; responsibilitiesDue: Responsibility[]; inboxWaiting: number;
}
