import { createContext, useContext } from 'react';
import type { CalendarEvent } from '../api/types';

/** Opens the task and event editors from any screen (provided by AppLayout). */
export interface Editors {
  newTask(defaults?: { dueAt?: string }): void;
  openTask(id: string): void;
  newEvent(start?: Date): void;
  /** `seed` is the clicked occurrence, so a repeating event opens on the right date. */
  openEvent(id: string, seed?: CalendarEvent): void;
}

export const EditorsContext = createContext<Editors | null>(null);

export function useEditors(): Editors {
  const v = useContext(EditorsContext);
  if (!v) throw new Error('useEditors must be used inside AppLayout');
  return v;
}
