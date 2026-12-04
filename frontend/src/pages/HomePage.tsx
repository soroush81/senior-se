import { Alert, Anchor, Badge, Button, Card, Group, Loader, Stack, Text, Title } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { curriculumQuery, type Curriculum, type Me } from '../api';
import { fa, kindLabel } from '../lessons/labels';

function TodayCard({ curriculum }: { curriculum: Curriculum }) {
  const { today } = curriculum;
  if (today.status === 'NO_START_DATE') {
    return (
      <Alert color="yellow" title="تاریخ شروع دوره تنظیم نشده">
        از <Anchor component={Link} to="/settings">تنظیمات</Anchor> تاریخ شروع را وارد کن تا «درس امروز» محاسبه شود.
      </Alert>
    );
  }
  if (today.status === 'NOT_STARTED') return <Alert color="blue">دوره هنوز شروع نشده است.</Alert>;
  if (today.status === 'FINISHED') return <Alert color="green">۳۶۴ روز برنامه تمام شده است.</Alert>;

  const session = curriculum.phases.flatMap((p) => p.weeks).flatMap((w) => w.sessions).find((s) => s.dayNo === today.dayNo);
  if (!session) return null;
  const kind = kindLabel[session.kind];
  return (
    <Card withBorder padding="lg" radius="md">
      <Stack gap="xs">
        <Text size="sm" c="dimmed">
          امروز: روز {fa.format(today.dayNo!)} از ۳۶۴ · هفته‌ی {fa.format(today.weekNo!)}
        </Text>
        <Title order={3} dir="auto" style={{ overflowWrap: 'anywhere' }}>{session.title}</Title>
        <Group gap={6}>
          <Badge variant="light" color={kind.color}>{kind.label}</Badge>
          <Badge variant="outline">{fa.format(session.estMinutes)} دقیقه</Badge>
        </Group>
        {session.contentStatus === 'SYLLABUS' ? (
          <Text size="sm" c="dimmed">محتوای این جلسه هنوز آماده نشده است.</Text>
        ) : (
          <Button component={Link} to={`/lessons/${session.dayNo}`} size="md">شروع درس امروز</Button>
        )}
      </Stack>
    </Card>
  );
}

export function HomePage({ me }: { me: Me }) {
  const curriculum = useQuery(curriculumQuery(me.preferences));
  return (
    <Stack gap="md">
      <Title order={2}>سلام {me.displayName}</Title>
      {curriculum.isPending && <Loader size="sm" aria-label="در حال بارگذاری" />}
      {curriculum.isError && (
        <Alert color="red" title="برنامه بارگذاری نشد">{curriculum.error.message}</Alert>
      )}
      {curriculum.data && <TodayCard curriculum={curriculum.data} />}
      <Text size="sm" c="dimmed">
        <Anchor component={Link} to="/roadmap">نقشه‌ی راه کامل</Anchor> · <Anchor component={Link} to="/lessons">همه‌ی درس‌ها</Anchor>
      </Text>
    </Stack>
  );
}
