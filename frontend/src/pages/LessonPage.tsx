import { Alert, Anchor, Badge, Button, Divider, Group, List, Loader, Paper, Stack, Text, Title } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { ApiError, fetchLesson, type Lesson, type LessonDay } from '../api';
import { codeAnchorId, fa, kindLabel, statusLabel } from '../lessons/labels';
import { LessonMarkdown } from '../lessons/LessonMarkdown';

const fence = (path: string, source: string) => {
  const lang = path.slice(path.lastIndexOf('.') + 1);
  const ticks = source.includes('```') ? '````' : '```';
  return `${ticks}${lang}\n${source.replace(/\n$/, '')}\n${ticks}`;
};

function LessonHeader({ day, lesson }: { day: LessonDay; lesson: Lesson | null }) {
  const kind = kindLabel[day.kind];
  return (
    <Stack gap={6}>
      <Text size="sm" c="dimmed">
        روز {fa.format(day.dayNo)} · هفته‌ی {fa.format(day.weekNo)} · روز {fa.format(day.dayOfWeek)}
      </Text>
      <Title order={2} dir="auto" style={{ overflowWrap: 'anywhere' }}>{lesson?.title ?? day.sessionTitle}</Title>
      <Group gap={6}>
        <Badge variant="light" color={kind.color}>{kind.label}</Badge>
        {lesson && (
          <>
            <Badge color={statusLabel[lesson.status].color}>{statusLabel[lesson.status].label}</Badge>
            <Badge variant="outline">{fa.format(lesson.minutes)} دقیقه</Badge>
            <Badge variant="outline">سختی {fa.format(lesson.difficulty)} از ۵</Badge>
          </>
        )}
      </Group>
      {lesson && lesson.status !== 'REVIEWED' && (
        <Alert color={statusLabel[lesson.status].color} variant="light" p="xs">
          <Text size="sm">
            وضعیت کیفیت: {statusLabel[lesson.status].label}
            {lesson.statusNote ? ` — ${lesson.statusNote}` : ''}
          </Text>
        </Alert>
      )}
    </Stack>
  );
}

function DayNav({ day }: { day: LessonDay }) {
  return (
    <Group justify="space-between">
      {day.previousDay ? (
        <Button component={Link} to={`/lessons/${day.previousDay}`} variant="default" size="xs">
          → روز {fa.format(day.previousDay)}
        </Button>
      ) : <span />}
      {day.nextDay ? (
        <Button component={Link} to={`/lessons/${day.nextDay}`} variant="default" size="xs">
          روز {fa.format(day.nextDay)} ←
        </Button>
      ) : <span />}
    </Group>
  );
}

export function LessonPage() {
  const dayNo = Number(useParams().dayNo);
  const valid = Number.isInteger(dayNo) && dayNo >= 1 && dayNo <= 364;
  const query = useQuery({
    queryKey: ['lesson', dayNo],
    queryFn: () => fetchLesson(dayNo),
    enabled: valid,
    staleTime: 5 * 60_000,
    retry: (count, error) => !(error instanceof ApiError && error.status === 404) && count < 2,
  });

  if (!valid || (query.isError && query.error instanceof ApiError && query.error.status === 404)) {
    return <Alert color="yellow">این روز در برنامه وجود ندارد.</Alert>;
  }
  if (query.isPending) return <Loader aria-label="در حال بارگذاری" />;
  if (query.isError) return <Alert color="red" title="درس بارگذاری نشد">{query.error.message}</Alert>;

  const day = query.data;
  const lesson = day.lesson;
  return (
    <Stack gap="md" maw={820}>
      <LessonHeader day={day} lesson={lesson} />
      <DayNav day={day} />
      {lesson ? (
        <>
          <Paper p={{ base: 'xs', sm: 'md' }} withBorder>
            {/* The header above already shows the lesson title (the body's leading '# ' line). */}
            <LessonMarkdown markdown={lesson.bodyMd.replace(/^# .*\r?\n/, '')} />
          </Paper>
          {Object.keys(lesson.code).length > 0 && (
            <Stack gap="sm">
              <Title order={3}>کد این درس</Title>
              {Object.entries(lesson.code).map(([path, source]) => (
                <Paper key={path} id={codeAnchorId(path)} p="xs" withBorder style={{ scrollMarginTop: 72 }}>
                  <Text size="sm" fw={600} dir="ltr" ta="left">{path}</Text>
                  <LessonMarkdown markdown={fence(path, source)} />
                </Paper>
              ))}
            </Stack>
          )}
          <Stack gap={4}>
            <Title order={3}>منابع</Title>
            {lesson.references.length === 0 ? (
              <Text size="sm" c="dimmed">این جلسه منبع خارجی ندارد (تمرین/مرور بر پایه‌ی درس‌های قبلی).</Text>
            ) : (
              <List size="sm" spacing={4}>
                {lesson.references.map((r) => (
                  <List.Item key={r.url}>
                    <Anchor href={r.url} target="_blank" rel="noopener noreferrer" dir="auto">{r.title}</Anchor>
                  </List.Item>
                ))}
              </List>
            )}
          </Stack>
        </>
      ) : (
        <Alert color="gray" title="محتوای این جلسه هنوز آماده نشده">
          <Text size="sm">
            محتوای هر ماه حدود یک ماه زودتر نوشته می‌شود. موضوع‌ها:{' '}
            <span dir="ltr">{day.topics.join(', ')}</span>
          </Text>
        </Alert>
      )}
      <Divider />
      <DayNav day={day} />
    </Stack>
  );
}
