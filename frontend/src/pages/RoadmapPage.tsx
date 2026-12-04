import { Accordion, Alert, Anchor, Badge, Group, List, Loader, Paper, Stack, Text, Title } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { fetchCurriculum, type Curriculum, type CurriculumSession, type SessionKind } from '../api';

const kindLabel: Record<SessionKind, { label: string; color: string }> = {
  CORE: { label: 'درس', color: 'indigo' },
  LAB: { label: 'آزمایشگاه', color: 'teal' },
  REVIEW: { label: 'مرور', color: 'gray' },
  EXAM: { label: 'آزمون', color: 'red' },
  PROJECT: { label: 'پروژه', color: 'grape' },
};

const fa = new Intl.NumberFormat('fa-IR');

function TodayBanner({ curriculum }: { curriculum: Curriculum }) {
  const { today } = curriculum;
  switch (today.status) {
    case 'NO_START_DATE':
      return (
        <Alert color="yellow" title="تاریخ شروع تنظیم نشده">
          برای دیدن جای امروز در برنامه، از <Anchor component={Link} to="/settings">تنظیمات</Anchor> تاریخ شروع را وارد کن.
        </Alert>
      );
    case 'NOT_STARTED':
      return <Alert color="blue">دوره هنوز شروع نشده است.</Alert>;
    case 'FINISHED':
      return <Alert color="green">۳۶۴ روز برنامه تمام شده است.</Alert>;
    default:
      return (
        <Alert color="indigo" title={`امروز: روز ${fa.format(today.dayNo!)} از ۳۶۴`}>
          هفته‌ی {fa.format(today.weekNo!)}، روز {fa.format(today.dayOfWeek!)}
        </Alert>
      );
  }
}

function SessionRow({ session, isToday }: { session: CurriculumSession; isToday: boolean }) {
  const kind = kindLabel[session.kind];
  return (
    <Paper
      withBorder={isToday}
      p="xs"
      radius="sm"
      bg={isToday ? 'var(--mantine-color-indigo-light)' : undefined}
      aria-current={isToday ? 'date' : undefined}
      data-testid={`session-${session.dayNo}`}
    >
      <Group gap="xs" wrap="nowrap" align="flex-start">
        <Text size="xs" c="dimmed" w={42} style={{ flexShrink: 0 }}>روز {fa.format(session.dayOfWeek)}</Text>
        <Stack gap={4} style={{ flex: 1, minWidth: 0 }}>
          <Text size="sm" dir="auto" style={{ overflowWrap: 'anywhere' }}>{session.title}</Text>
          <Group gap={6}>
            <Badge size="xs" variant="light" color={kind.color}>{kind.label}</Badge>
            {session.contentStatus !== 'SYLLABUS' && (
              <Badge size="xs" variant="outline" color="green">محتوا آماده</Badge>
            )}
            {isToday && <Badge size="xs" color="indigo">امروز</Badge>}
          </Group>
        </Stack>
      </Group>
    </Paper>
  );
}

export function RoadmapPage() {
  const curriculum = useQuery({ queryKey: ['curriculum'], queryFn: fetchCurriculum, staleTime: 5 * 60_000 });

  if (curriculum.isPending) {
    return <Loader aria-label="در حال بارگذاری" />;
  }
  if (curriculum.isError) {
    return <Alert color="red" title="نقشه‌ی راه بارگذاری نشد">{curriculum.error.message}</Alert>;
  }
  const data = curriculum.data;
  const todayDay = data.today.status === 'ACTIVE' ? data.today.dayNo : null;
  const todayWeek = data.today.status === 'ACTIVE' ? data.today.weekNo : null;
  const currentPhase =
    todayWeek == null ? 1 : (data.phases.find((p) => p.weeks.some((w) => w.week === todayWeek))?.month ?? 1);

  return (
    <Stack gap="md">
      <Group justify="space-between" align="baseline">
        <Title order={2}>نقشه‌ی راه</Title>
        <Text size="xs" c="dimmed" dir="ltr">curriculum {data.version}</Text>
      </Group>
      <TodayBanner curriculum={data} />
      <Accordion variant="separated" defaultValue={String(currentPhase)}>
        {data.phases.map((phase) => (
          <Accordion.Item key={phase.month} value={String(phase.month)}>
            <Accordion.Control>
              <Text fw={600}>ماه {fa.format(phase.month)} — {phase.titleFa}</Text>
              <Text size="xs" c="dimmed" dir="ltr" ta="right">{phase.title}</Text>
            </Accordion.Control>
            <Accordion.Panel>
              <Stack gap="sm">
                <List size="sm" spacing={2}>
                  {phase.objectives.map((o) => <List.Item key={o}>{o}</List.Item>)}
                </List>
                <Group gap={6}>
                  {Object.entries(phase.targets).map(([domain, level]) => (
                    <Badge key={domain} variant="dot" dir="ltr">{domain} ≥ {level}</Badge>
                  ))}
                </Group>
                {phase.project && <Text size="sm"><b>پروژه:</b> {phase.project}</Text>}
                <Accordion
                  defaultValue={todayWeek != null && phase.weeks.some((w) => w.week === todayWeek) ? String(todayWeek) : null}
                >
                  {phase.weeks.map((week) => (
                    <Accordion.Item key={week.week} value={String(week.week)}>
                      <Accordion.Control>
                        <Text size="sm" fw={500}>
                          هفته‌ی {fa.format(week.week)}: <span dir="auto">{week.theme}</span>
                        </Text>
                      </Accordion.Control>
                      <Accordion.Panel>
                        <Stack gap={6}>
                          {week.sessions.map((s) => (
                            <SessionRow key={s.dayNo} session={s} isToday={s.dayNo === todayDay} />
                          ))}
                        </Stack>
                      </Accordion.Panel>
                    </Accordion.Item>
                  ))}
                </Accordion>
              </Stack>
            </Accordion.Panel>
          </Accordion.Item>
        ))}
      </Accordion>
    </Stack>
  );
}
