import { Alert, Button, Card, NumberInput, SegmentedControl, Select, Stack, Text, TextInput, Title, useMantineColorScheme } from '@mantine/core';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { updateMe, type Me } from '../api';
import { ChangePasswordForm } from '../auth/ChangePasswordForm';

const timezones: string[] =
  typeof Intl.supportedValuesOf === 'function' ? Intl.supportedValuesOf('timeZone') : ['Europe/Amsterdam'];

export function SettingsPage({ me }: { me: Me }) {
  const queryClient = useQueryClient();
  const { setColorScheme } = useMantineColorScheme();
  const [displayName, setDisplayName] = useState(me.displayName);
  const [timezone, setTimezone] = useState(me.preferences.timezone);
  const [startDate, setStartDate] = useState(me.preferences.curriculumStartDate ?? '');
  const [dailyMinutes, setDailyMinutes] = useState<number>(me.preferences.dailyMinutes);
  const [calendar, setCalendar] = useState(me.preferences.calendar);
  const [theme, setTheme] = useState(me.preferences.theme);

  const save = useMutation({
    mutationFn: updateMe,
    onSuccess: (updated) => {
      queryClient.setQueryData(['me'], updated);
      setColorScheme(updated.preferences.theme);
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate({
      displayName,
      timezone,
      calendar,
      theme,
      dailyMinutes,
      ...(startDate ? { curriculumStartDate: startDate } : {}),
    });
  }

  return (
    <Stack gap="lg" maw={560}>
      <Title order={2}>تنظیمات</Title>
      <Card withBorder radius="md" p="lg">
        <form onSubmit={submit}>
          <Stack>
            <Title order={4}>پروفایل و برنامه</Title>
            <Text size="sm" c="dimmed" dir="ltr" ta="right">{me.email}</Text>
            <TextInput label="نام نمایشی" value={displayName} maxLength={80}
              onChange={(e) => setDisplayName(e.currentTarget.value)} />
            <Select label="منطقه‌ی زمانی" description="زمان اعلان‌ها و «درس امروز» بر این اساس است"
              data={timezones} searchable value={timezone} dir="ltr"
              onChange={(v) => v && setTimezone(v)} allowDeselect={false} />
            <TextInput label="تاریخ شروع دوره" type="date" dir="ltr" value={startDate}
              onChange={(e) => setStartDate(e.currentTarget.value)} />
            <NumberInput label="دقیقه در روز" min={15} max={240} step={15} value={dailyMinutes}
              onChange={(v) => typeof v === 'number' && setDailyMinutes(v)} />
            <div>
              <Text size="sm" fw={500} mb={4}>تقویم</Text>
              <SegmentedControl value={calendar} onChange={(v) => setCalendar(v as Me['preferences']['calendar'])}
                data={[{ label: 'شمسی', value: 'jalali' }, { label: 'میلادی', value: 'gregorian' }]} />
            </div>
            <div>
              <Text size="sm" fw={500} mb={4}>تم</Text>
              <SegmentedControl value={theme} onChange={(v) => setTheme(v as Me['preferences']['theme'])}
                data={[{ label: 'خودکار', value: 'auto' }, { label: 'روشن', value: 'light' }, { label: 'تیره', value: 'dark' }]} />
            </div>
            {save.isError && <Alert color="red">{save.error.message}</Alert>}
            {save.isSuccess && <Alert color="green">ذخیره شد.</Alert>}
            <Button type="submit" loading={save.isPending}>ذخیره</Button>
          </Stack>
        </form>
      </Card>
      <Card withBorder radius="md" p="lg">
        <Stack>
          <Title order={4}>تغییر رمز عبور</Title>
          <ChangePasswordForm onChanged={() => {}} />
        </Stack>
      </Card>
    </Stack>
  );
}
