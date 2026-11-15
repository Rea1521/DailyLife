import DateTimePicker, { DateTimePickerAndroid } from '@react-native-community/datetimepicker';
import { createContext, useCallback, useContext, useMemo, useRef, useState, type ReactNode } from 'react';
import {
  ActivityIndicator, Alert, Modal, Platform, Pressable, RefreshControl, ScrollView, StyleSheet, Text, TextInput, View,
  type StyleProp, type TextInputProps, type TextStyle, type ViewStyle,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { formatDay, formatTime } from './lib/dates';
import { useTheme } from './theme';

// ---------------------------------------------------------------- layout and text

export function Screen({ children, onRefresh, refreshing, scroll = true, edges }: {
  children: ReactNode; onRefresh?: () => void; refreshing?: boolean; scroll?: boolean; edges?: ('top' | 'bottom')[];
}) {
  const t = useTheme();
  return (
    <SafeAreaView style={{ flex: 1, backgroundColor: t.bg }} edges={edges ?? ['bottom']}>
      {scroll ? (
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled"
          refreshControl={onRefresh ? <RefreshControl refreshing={!!refreshing} onRefresh={onRefresh} tintColor={t.accent} /> : undefined}>
          {children}
        </ScrollView>
      ) : <View style={[styles.content, { flex: 1 }]}>{children}</View>}
    </SafeAreaView>
  );
}

export function Txt({ children, kind = 'body', color, style, numberOfLines }: {
  children: ReactNode; kind?: 'h1' | 'h2' | 'body' | 'small' | 'label' | 'section'; color?: string;
  style?: StyleProp<TextStyle>; numberOfLines?: number;
}) {
  const t = useTheme();
  const base: Record<string, TextStyle> = {
    h1: { fontSize: 28, fontWeight: '700', color: t.ink },
    h2: { fontSize: 18, fontWeight: '600', color: t.ink },
    body: { fontSize: 16, color: t.ink },
    small: { fontSize: 13, color: t.muted },
    label: { fontSize: 14, fontWeight: '500', color: t.ink, marginBottom: 4 },
    section: { fontSize: 12, fontWeight: '600', letterSpacing: 0.6, textTransform: 'uppercase', color: t.muted },
  };
  return <Text numberOfLines={numberOfLines} style={[base[kind], color ? { color } : null, style]}>{children}</Text>;
}

export function Card({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  const t = useTheme();
  return <View style={[styles.card, { backgroundColor: t.surface, borderColor: t.line }, style]}>{children}</View>;
}

export function Row({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  return <View style={[{ flexDirection: 'row', alignItems: 'center', gap: 10 }, style]}>{children}</View>;
}

// ---------------------------------------------------------------- controls

export function Btn({ title, onPress, kind = 'default', disabled, style, accessibilityLabel }: {
  title: string; onPress: () => void; kind?: 'primary' | 'default' | 'danger' | 'ghost'; disabled?: boolean;
  style?: StyleProp<ViewStyle>; accessibilityLabel?: string;
}) {
  const t = useTheme();
  const bg = kind === 'primary' ? t.primary : kind === 'ghost' ? 'transparent' : t.surface;
  const fg = kind === 'primary' ? t.onPrimary : kind === 'danger' ? t.warn : kind === 'ghost' ? t.accent : t.ink;
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={accessibilityLabel ?? title} accessibilityState={{ disabled: !!disabled }}
      disabled={disabled} onPress={onPress}
      style={({ pressed }) => [styles.btn, {
        backgroundColor: bg, borderColor: kind === 'primary' || kind === 'ghost' ? 'transparent' : t.lineStrong,
        opacity: disabled ? 0.5 : pressed ? 0.8 : 1,
      }, style]}>
      <Text style={{ color: fg, fontSize: 15, fontWeight: kind === 'primary' ? '600' : '500' }}>{title}</Text>
    </Pressable>
  );
}

export function Input({ label, error, style, ...props }: TextInputProps & { label?: string; error?: string }) {
  const t = useTheme();
  return (
    <View style={{ gap: 0 }}>
      {label && <Txt kind="label">{label}</Txt>}
      <TextInput accessibilityLabel={label ?? props.placeholder} placeholderTextColor={t.muted} {...props}
        style={[styles.input, { borderColor: t.lineStrong, backgroundColor: t.surface, color: t.ink },
          props.multiline ? { minHeight: 96, textAlignVertical: 'top', paddingTop: 10 } : null, style]} />
      {error ? <Txt kind="small" color={t.warn} style={{ marginTop: 4 }}>{error}</Txt> : null}
    </View>
  );
}

export function Check({ checked, onPress, label, disabled }: { checked: boolean; onPress: () => void; label: string; disabled?: boolean }) {
  const t = useTheme();
  return (
    <Pressable accessibilityRole="checkbox" accessibilityState={{ checked, disabled: !!disabled }} accessibilityLabel={label}
      disabled={disabled} onPress={onPress} hitSlop={10} style={styles.checkTouch}>
      <View style={[styles.check, { borderColor: checked ? t.primary : t.lineStrong, backgroundColor: checked ? t.primary : t.surface }]}>
        {checked && <Text style={{ color: t.onPrimary, fontSize: 14, fontWeight: '700', lineHeight: 18 }}>✓</Text>}
      </View>
    </Pressable>
  );
}

export function Chips<T extends string | number>({ options, value, onChange, label }: {
  options: { value: T; label: string }[]; value: T; onChange: (v: T) => void; label?: string;
}) {
  const t = useTheme();
  return (
    <View>
      {label && <Txt kind="label">{label}</Txt>}
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
        {options.map((o) => {
          const on = o.value === value;
          return (
            <Pressable key={String(o.value)} accessibilityRole="button" accessibilityState={{ selected: on }} onPress={() => onChange(o.value)}
              style={[styles.chipBtn, { backgroundColor: on ? t.ink : t.surface, borderColor: on ? t.ink : t.lineStrong }]}>
              <Text style={{ color: on ? t.surface : t.ink, fontSize: 14, fontWeight: '500' }}>{o.label}</Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

export function Tag({ text, warn }: { text: string; warn?: boolean }) {
  const t = useTheme();
  return (
    <View style={{ backgroundColor: warn ? t.warnSoft : t.chip, borderRadius: 999, paddingHorizontal: 10, paddingVertical: 3 }}>
      <Text style={{ color: warn ? t.warn : t.chipInk, fontSize: 12, fontWeight: '500' }}>{text}</Text>
    </View>
  );
}

/** A picker for a short list: shows the current choice; tapping opens the options. */
export function Select<T extends string | number>({ label, value, options, onChange }: {
  label: string; value: T; options: { value: T; label: string }[]; onChange: (v: T) => void;
}) {
  const t = useTheme();
  const [open, setOpen] = useState(false);
  const current = options.find((o) => o.value === value);
  return (
    <View>
      <Txt kind="label">{label}</Txt>
      <Pressable accessibilityRole="button" accessibilityLabel={`${label}: ${current?.label ?? 'not set'}`} onPress={() => setOpen(true)}
        style={[styles.input, { borderColor: t.lineStrong, backgroundColor: t.surface, justifyContent: 'center' }]}>
        <Text style={{ color: t.ink, fontSize: 16 }}>{current?.label ?? 'Choose'}</Text>
      </Pressable>
      <Modal visible={open} transparent animationType="fade" onRequestClose={() => setOpen(false)}>
        <Pressable style={styles.backdrop} onPress={() => setOpen(false)} accessibilityLabel="Close">
          <Pressable style={[styles.sheet, { backgroundColor: t.surface }]} onPress={() => {}}>
            <Txt kind="h2" style={{ marginBottom: 8 }}>{label}</Txt>
            <ScrollView style={{ maxHeight: 420 }}>
              {options.map((o) => (
                <Pressable key={String(o.value)} accessibilityRole="button" accessibilityState={{ selected: o.value === value }}
                  onPress={() => { onChange(o.value); setOpen(false); }}
                  style={{ minHeight: 48, justifyContent: 'center', borderBottomWidth: 1, borderBottomColor: t.lineSoft }}>
                  <Text style={{ color: o.value === value ? t.accent : t.ink, fontSize: 16, fontWeight: o.value === value ? '600' : '400' }}>{o.label}</Text>
                </Pressable>
              ))}
            </ScrollView>
          </Pressable>
        </Pressable>
      </Modal>
    </View>
  );
}

/** Date, or date and time. Android uses the system dialogs; iOS a spinner in a sheet. */
export function DateField({ label, value, onChange, mode = 'datetime', clearable }: {
  label: string; value: Date | null; onChange: (d: Date | null) => void; mode?: 'date' | 'datetime'; clearable?: boolean;
}) {
  const t = useTheme();
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState<Date>(value ?? new Date());
  const text = value ? (mode === 'date' ? formatDay(value) : `${formatDay(value)}, ${formatTime(value)}`) : 'Not set';

  const start = () => {
    const base = value ?? (() => { const d = new Date(); d.setMinutes(0, 0, 0); d.setHours(d.getHours() + 1); return d; })();
    if (Platform.OS === 'android') {
      DateTimePickerAndroid.open({
        value: base, mode: 'date',
        onChange: (e, date) => {
          if (e.type !== 'set' || !date) return;
          if (mode === 'date') { onChange(date); return; }
          DateTimePickerAndroid.open({
            value: date, mode: 'time', is24Hour: true,
            onChange: (e2, time) => { if (e2.type === 'set' && time) onChange(time); },
          });
        },
      });
    } else {
      setDraft(base);
      setOpen(true);
    }
  };

  return (
    <View>
      <Txt kind="label">{label}</Txt>
      <Row>
        <Pressable accessibilityRole="button" accessibilityLabel={`${label}: ${text}`} onPress={start}
          style={[styles.input, { flex: 1, borderColor: t.lineStrong, backgroundColor: t.surface, justifyContent: 'center' }]}>
          <Text style={{ color: value ? t.ink : t.muted, fontSize: 16 }}>{text}</Text>
        </Pressable>
        {clearable && value && <Btn title="Clear" kind="ghost" onPress={() => onChange(null)} accessibilityLabel={`Clear ${label}`} />}
      </Row>
      {Platform.OS === 'ios' && (
        <Modal visible={open} transparent animationType="slide" onRequestClose={() => setOpen(false)}>
          <View style={[styles.backdrop, { justifyContent: 'flex-end', padding: 0 }]}>
            <View style={{ backgroundColor: t.surface, padding: 16, borderTopLeftRadius: 16, borderTopRightRadius: 16 }}>
              <DateTimePicker value={draft} mode={mode} display="spinner" themeVariant={t.dark ? 'dark' : 'light'}
                onChange={(_, d) => { if (d) setDraft(d); }} />
              <Row style={{ justifyContent: 'flex-end', marginTop: 8 }}>
                <Btn title="Cancel" onPress={() => setOpen(false)} />
                <Btn title="Done" kind="primary" onPress={() => { onChange(draft); setOpen(false); }} />
              </Row>
            </View>
          </View>
        </Modal>
      )}
    </View>
  );
}

export function ProgressBar({ value, label }: { value: number; label: string }) {
  const t = useTheme();
  const v = Math.max(0, Math.min(100, value));
  return (
    <View accessibilityRole="progressbar" accessibilityLabel={label} accessibilityValue={{ min: 0, max: 100, now: v }}
      style={{ height: 10, borderRadius: 999, backgroundColor: t.chip, overflow: 'hidden' }}>
      <View style={{ width: `${v}%`, height: '100%', backgroundColor: t.primary, borderRadius: 999 }} />
    </View>
  );
}

// ---------------------------------------------------------------- states

export function Loading({ label = 'Loading' }: { label?: string }) {
  const t = useTheme();
  return <Row style={{ paddingVertical: 16 }}><ActivityIndicator color={t.accent} /><Txt kind="small">{label}</Txt></Row>;
}

export function ErrorNote({ error, retry }: { error: unknown; retry?: () => void }) {
  const t = useTheme();
  if (!error) return null;
  return (
    <View accessibilityRole="alert" style={{ backgroundColor: t.warnSoft, borderColor: t.warnLine, borderWidth: 1, borderRadius: 10, padding: 12, gap: 8 }}>
      <Text style={{ color: t.warn, fontSize: 14 }}>{error instanceof Error ? error.message : 'Something went wrong.'}</Text>
      {retry && <Btn title="Try again" onPress={retry} />}
    </View>
  );
}

export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <View style={{ paddingVertical: 28, alignItems: 'center', gap: 6 }}>
      <Txt kind="h2">{title}</Txt>
      {children ? <Txt kind="small" style={{ textAlign: 'center' }}>{children}</Txt> : null}
    </View>
  );
}

export function confirm(title: string, message: string, action: string, onYes: () => void) {
  Alert.alert(title, message, [{ text: 'Cancel', style: 'cancel' }, { text: action, style: 'destructive', onPress: onYes }]);
}

// ---------------------------------------------------------------- toast

interface ToastApi { show(message: string): void }
const ToastContext = createContext<ToastApi>({ show: () => {} });
export const useToast = () => useContext(ToastContext);

export function ToastProvider({ children }: { children: ReactNode }) {
  const t = useTheme();
  const [message, setMessage] = useState<string | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const show = useCallback((m: string) => {
    if (timer.current) clearTimeout(timer.current);
    setMessage(m);
    timer.current = setTimeout(() => setMessage(null), 3500);
  }, []);
  const value = useMemo(() => ({ show }), [show]);
  return (
    <ToastContext.Provider value={value}>
      {children}
      {message && (
        <View pointerEvents="none" accessibilityLiveRegion="polite" style={styles.toastWrap}>
          <View style={{ backgroundColor: t.dark ? '#2B3040' : '#171A21', borderRadius: 10, paddingHorizontal: 16, paddingVertical: 10, maxWidth: '90%' }}>
            <Text style={{ color: '#FFFFFF', fontSize: 14 }}>{message}</Text>
          </View>
        </View>
      )}
    </ToastContext.Provider>
  );
}

const styles = StyleSheet.create({
  content: { padding: 16, gap: 16 },
  card: { borderWidth: 1, borderRadius: 14, padding: 16 },
  btn: { minHeight: 44, paddingHorizontal: 16, borderRadius: 10, borderWidth: 1, alignItems: 'center', justifyContent: 'center' },
  input: { minHeight: 44, borderWidth: 1, borderRadius: 10, paddingHorizontal: 12, fontSize: 16 },
  checkTouch: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center', marginLeft: -10 },
  check: { width: 24, height: 24, borderRadius: 6, borderWidth: 2, alignItems: 'center', justifyContent: 'center' },
  chipBtn: { minHeight: 44, paddingHorizontal: 14, borderRadius: 999, borderWidth: 1, alignItems: 'center', justifyContent: 'center' },
  backdrop: { flex: 1, backgroundColor: 'rgba(0,0,0,0.4)', justifyContent: 'center', padding: 24 },
  sheet: { borderRadius: 16, padding: 16 },
  toastWrap: { position: 'absolute', left: 0, right: 0, bottom: 90, alignItems: 'center' },
});
