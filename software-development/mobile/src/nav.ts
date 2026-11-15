import { useNavigation } from '@react-navigation/native';
import type { NativeStackNavigationProp, NativeStackScreenProps } from '@react-navigation/native-stack';
import type { CalendarEvent } from './api/types';

export type RootStack = {
  Tabs: undefined;
  TaskEditor: { id?: string; dueAt?: string } | undefined;
  EventEditor: { id?: string; seed?: CalendarEvent; start?: string } | undefined;
  PlanMyDay: undefined;
  Inbox: undefined;
  Notes: undefined;
  NoteEditor: { id?: string } | undefined;
  Goals: undefined;
  Habits: undefined;
  Bills: undefined;
  BillEditor: { id?: string } | undefined;
  Review: undefined;
  Notifications: undefined;
  Settings: undefined;
};

export type AuthStack = { Login: { notice?: string } | undefined; Register: undefined; Forgot: undefined };
export type TabList = { Home: undefined; Tasks: undefined; Calendar: undefined; More: undefined };

export type ScreenProps<T extends keyof RootStack> = NativeStackScreenProps<RootStack, T>;
export type AuthProps<T extends keyof AuthStack> = NativeStackScreenProps<AuthStack, T>;
export const useNav = () => useNavigation<NativeStackNavigationProp<RootStack>>();
