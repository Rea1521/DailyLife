import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { DarkTheme, DefaultTheme, NavigationContainer } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { QueryClient, QueryClientProvider, useQuery } from '@tanstack/react-query';
import { StatusBar } from 'expo-status-bar';
import { useEffect } from 'react';
import { Text, View } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { api, ApiError } from './src/api/client';
import { useSettings } from './src/api/hooks';
import type { Reminder } from './src/api/types';
import { AuthProvider, useAuth } from './src/auth/AuthContext';
import { syncReminderNotifications } from './src/lib/notifications';
import type { AuthStack, RootStack, TabList } from './src/nav';
import { Forgot, Login, Register } from './src/screens/Auth';
import { BillEditor, Bills } from './src/screens/Bills';
import { CalendarScreen } from './src/screens/Calendar';
import { EventEditor } from './src/screens/EventEditor';
import { Goals } from './src/screens/Goals';
import { Habits } from './src/screens/Habits';
import { Home } from './src/screens/Home';
import { Inbox } from './src/screens/Inbox';
import { More } from './src/screens/More';
import { NoteEditor, Notes } from './src/screens/Notes';
import { Notifications } from './src/screens/Notifications';
import { PlanMyDay } from './src/screens/PlanMyDay';
import { Review } from './src/screens/Review';
import { Settings } from './src/screens/Settings';
import { TaskEditor } from './src/screens/TaskEditor';
import { Tasks } from './src/screens/Tasks';
import { setThemePreference, useTheme } from './src/theme';
import { Btn, Loading, Screen, ToastProvider, Txt } from './src/ui';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: (count, error) => count < 2 && (!(error instanceof ApiError) || error.status === 0 || error.status >= 500),
    },
  },
});

const Root = createNativeStackNavigator<RootStack>();
const Auth = createNativeStackNavigator<AuthStack>();
const Tab = createBottomTabNavigator<TabList>();

const TAB_MARK: Record<keyof TabList, string> = { Home: '⌂', Tasks: '✓', Calendar: '▦', More: '≡' };

function Tabs() {
  const t = useTheme();
  return (
    <Tab.Navigator
      screenOptions={({ route }) => ({
        headerShown: false,
        tabBarActiveTintColor: t.accent,
        tabBarInactiveTintColor: t.muted,
        tabBarStyle: { backgroundColor: t.surface, borderTopColor: t.line },
        tabBarLabelStyle: { fontSize: 12, fontWeight: '500' },
        tabBarIcon: ({ color }) => <Text style={{ color, fontSize: 20 }} accessibilityElementsHidden>{TAB_MARK[route.name]}</Text>,
      })}>
      <Tab.Screen name="Home" component={Home} options={{ title: 'Today' }} />
      <Tab.Screen name="Tasks" component={Tasks} />
      <Tab.Screen name="Calendar" component={CalendarScreen} />
      <Tab.Screen name="More" component={More} />
    </Tab.Navigator>
  );
}

/** Keeps the phone's local notifications in step with the pending reminders (DEC-13), and the theme with Settings. */
function Background() {
  const settings = useSettings();
  const pending = useQuery({ queryKey: ['reminders', 'all-pending'], queryFn: () => api<Reminder[]>('/reminders') });
  const theme = settings.data?.theme;
  useEffect(() => { if (theme) setThemePreference(theme); }, [theme]);
  useEffect(() => { if (pending.data) void syncReminderNotifications(pending.data); }, [pending.data]);
  return null;
}

function SignedIn() {
  const t = useTheme();
  return (
    <>
      <Background />
      <Root.Navigator screenOptions={{ headerStyle: { backgroundColor: t.surface }, headerTintColor: t.ink, headerBackTitle: 'Back', contentStyle: { backgroundColor: t.bg } }}>
        <Root.Screen name="Tabs" component={Tabs} options={{ headerShown: false }} />
        <Root.Screen name="TaskEditor" component={TaskEditor} options={{ title: 'Task' }} />
        <Root.Screen name="EventEditor" component={EventEditor} options={{ title: 'Event' }} />
        <Root.Screen name="PlanMyDay" component={PlanMyDay} options={{ title: 'Plan my day' }} />
        <Root.Screen name="Inbox" component={Inbox} />
        <Root.Screen name="Notes" component={Notes} />
        <Root.Screen name="NoteEditor" component={NoteEditor} options={{ title: 'Note' }} />
        <Root.Screen name="Goals" component={Goals} />
        <Root.Screen name="Habits" component={Habits} />
        <Root.Screen name="Bills" component={Bills} options={{ title: 'Bills and renewals' }} />
        <Root.Screen name="BillEditor" component={BillEditor} options={{ title: 'Bill or renewal' }} />
        <Root.Screen name="Review" component={Review} options={{ title: 'Weekly review' }} />
        <Root.Screen name="Notifications" component={Notifications} />
        <Root.Screen name="Settings" component={Settings} />
      </Root.Navigator>
    </>
  );
}

function Shell() {
  const { status, retry } = useAuth();
  const t = useTheme();
  const base = t.dark ? DarkTheme : DefaultTheme;
  const navTheme = { ...base, colors: { ...base.colors, background: t.bg, card: t.surface, text: t.ink, border: t.line, primary: t.accent } };

  if (status === 'loading') {
    return <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: t.bg }}><Loading label="Opening DailyLife" /></View>;
  }
  if (status === 'offline') {
    return (
      <Screen edges={['top', 'bottom']}>
        <Txt kind="h1">No connection</Txt>
        <Txt>DailyLife could not be reached. Check your connection, then try again. You are still signed in.</Txt>
        <Btn title="Try again" kind="primary" onPress={retry} />
      </Screen>
    );
  }
  return (
    <NavigationContainer theme={navTheme}>
      {status === 'signedIn' ? <SignedIn /> : (
        <Auth.Navigator screenOptions={{ headerShown: false }}>
          <Auth.Screen name="Login" component={Login} />
          <Auth.Screen name="Register" component={Register} />
          <Auth.Screen name="Forgot" component={Forgot} />
        </Auth.Navigator>
      )}
      <StatusBar style={t.dark ? 'light' : 'dark'} />
    </NavigationContainer>
  );
}

export default function App() {
  return (
    <SafeAreaProvider>
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <ToastProvider>
            <Shell />
          </ToastProvider>
        </AuthProvider>
      </QueryClientProvider>
    </SafeAreaProvider>
  );
}
