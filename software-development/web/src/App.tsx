import { Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import { AppLayout } from './components/AppLayout';
import { Spinner } from './components/ui';
import { ForgotPassword, Login, Register, ResetPassword, RestoreAccount } from './pages/AuthPages';
import { CalendarPage } from './pages/Calendar';
import { Goals } from './pages/Goals';
import { Habits } from './pages/Habits';
import { Inbox } from './pages/Inbox';
import { Notes } from './pages/Notes';
import { Notifications } from './pages/Notifications';
import { Responsibilities } from './pages/Responsibilities';
import { Review } from './pages/Review';
import { SettingsPage } from './pages/Settings';
import { Tasks } from './pages/Tasks';
import { Today } from './pages/Today';

function Protected() {
  const { status } = useAuth();
  const location = useLocation();
  if (status === 'loading') return <div className="flex h-full items-center justify-center"><Spinner label="Opening DailyLife" /></div>;
  if (status === 'signedOut') return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <AppLayout />;
}

function PublicOnly() {
  const { status } = useAuth();
  if (status === 'loading') return <div className="flex h-full items-center justify-center"><Spinner label="Opening DailyLife" /></div>;
  if (status === 'signedIn') return <Navigate to="/" replace />;
  return <Outlet />;
}

export function App() {
  return (
    <Routes>
      <Route element={<PublicOnly />}>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
      </Route>
      {/* Links from emails work whether or not someone is signed in. */}
      <Route path="/reset-password" element={<ResetPassword />} />
      <Route path="/restore-account" element={<RestoreAccount />} />
      <Route element={<Protected />}>
        <Route index element={<Today />} />
        <Route path="/tasks" element={<Tasks />} />
        <Route path="/calendar" element={<CalendarPage />} />
        <Route path="/notes" element={<Notes />} />
        <Route path="/inbox" element={<Inbox />} />
        <Route path="/goals" element={<Goals />} />
        <Route path="/habits" element={<Habits />} />
        <Route path="/responsibilities" element={<Responsibilities />} />
        <Route path="/review" element={<Review />} />
        <Route path="/notifications" element={<Notifications />} />
        <Route path="/settings" element={<SettingsPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
