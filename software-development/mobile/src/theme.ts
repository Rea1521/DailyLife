import { useColorScheme } from 'react-native';

// The same tokens as the web app (spec 13.3, DEC-16).
const light = {
  bg: '#F4F5F7', surface: '#FFFFFF', line: '#E3E6EB', lineSoft: '#EEF0F3', lineStrong: '#C8CDD6',
  ink: '#171A21', muted: '#586172', primary: '#2F4AC0', onPrimary: '#FFFFFF', accent: '#2F4AC0',
  accentSoft: '#E9EDFB', accentLine: '#C9D3F5', accentInk: '#1F3391',
  warn: '#8F3A0A', warnSoft: '#FCEEE4', warnLine: '#F3D3BC', chip: '#EEF0F3', chipInk: '#3A4352',
  badge: '#F2A15F', onBadge: '#171A21', dark: false,
};
const dark: typeof light = {
  bg: '#0F1116', surface: '#171A21', line: '#2B3040', lineSoft: '#232733', lineStrong: '#454C5E',
  ink: '#F1F3F7', muted: '#A3ABBA', primary: '#3D58D6', onPrimary: '#FFFFFF', accent: '#9DB0FF',
  accentSoft: '#232B4D', accentLine: '#36427A', accentInk: '#C5D0FF',
  warn: '#F2A15F', warnSoft: '#3A2416', warnLine: '#5A3820', chip: '#2B3040', chipInk: '#D5DAE4',
  badge: '#F2A15F', onBadge: '#171A21', dark: true,
};

export type Theme = typeof light;

let preference: 'LIGHT' | 'DARK' | 'SYSTEM' = 'SYSTEM';
const listeners = new Set<() => void>();

/** Called when Settings load or change, so the app follows the user's theme choice. */
export function setThemePreference(p: 'LIGHT' | 'DARK' | 'SYSTEM') {
  if (p === preference) return;
  preference = p;
  listeners.forEach((l) => l());
}

import { useSyncExternalStore } from 'react';

export function useTheme(): Theme {
  const system = useColorScheme();
  const pref = useSyncExternalStore(
    (cb) => { listeners.add(cb); return () => { listeners.delete(cb); }; },
    () => preference,
  );
  const isDark = pref === 'DARK' || (pref === 'SYSTEM' && system === 'dark');
  return isDark ? dark : light;
}
