import { Alert, Anchor, Badge, Button, Group, Loader, Stack, Text, Title } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { fetchCurriculum } from '../api';
import { fa, kindLabel } from '../lessons/labels';

/** Today's lesson plus every session whose content is ready. */
export function LessonsPage() {
  const curriculum = useQuery({ queryKey: ['curriculum'], queryFn: fetchCurriculum, staleTime: 5 * 60_000 });

  if (curriculum.isPending) return <Loader aria-label="در حال بارگذاری" />;
  if (curriculum.isError) {
    return <Alert color="red" title="درس‌ها بارگذاری نشد">{curriculum.error.message}</Alert>;
  }
  const { today, phases } = curriculum.data;
  const ready = phases.flatMap((p) => p.weeks).flatMap((w) => w.sessions).filter((s) => s.contentStatus !== 'SYLLABUS');

  return (
    <Stack gap="md">
      <Title order={2}>درس‌های روزانه</Title>
      {today.status === 'ACTIVE' ? (
        <Button component={Link} to={`/lessons/${today.dayNo}`} size="md">
          درس امروز (روز {fa.format(today.dayNo!)})
        </Button>
      ) : today.status === 'NO_START_DATE' ? (
        <Alert color="yellow">
          برای «درس امروز»، از <Anchor component={Link} to="/settings">تنظیمات</Anchor> تاریخ شروع را وارد کن.
        </Alert>
      ) : (
        <Alert color="blue">{today.status === 'NOT_STARTED' ? 'دوره هنوز شروع نشده است.' : 'دوره تمام شده است.'}</Alert>
      )}
      <Text fw={600}>درس‌های آماده ({fa.format(ready.length)})</Text>
      <Stack gap={6}>
        {ready.map((s) => (
          <Group key={s.dayNo} gap="xs" wrap="nowrap" align="flex-start">
            <Text size="xs" c="dimmed" w={52} style={{ flexShrink: 0 }}>روز {fa.format(s.dayNo)}</Text>
            <Stack gap={2} style={{ minWidth: 0 }}>
              <Anchor component={Link} to={`/lessons/${s.dayNo}`} size="sm" dir="auto" style={{ overflowWrap: 'anywhere' }}>
                {s.title}
              </Anchor>
              <Badge size="xs" variant="light" color={kindLabel[s.kind].color}>{kindLabel[s.kind].label}</Badge>
            </Stack>
          </Group>
        ))}
      </Stack>
    </Stack>
  );
}
