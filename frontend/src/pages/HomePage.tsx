import { Alert, Badge, Card, Group, Loader, Stack, Text, Title } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { fetchSystemInfo } from '../api';

export function HomePage() {
  const info = useQuery({ queryKey: ['system-info'], queryFn: fetchSystemInfo, retry: false });

  return (
    <Stack gap="md">
      <Title order={2}>داشبورد</Title>
      <Text c="dimmed">
        نسخه‌ی پایه (M0). داشبورد کامل با درس امروز، پیشرفت و Competencyها در M4 ساخته می‌شود.
      </Text>
      <Card withBorder padding="lg" radius="md">
        <Title order={4} mb="sm">وضعیت سیستم</Title>
        {info.isPending && <Loader size="sm" aria-label="در حال بارگذاری" />}
        {info.isError && (
          <Alert color="red" title="Backend در دسترس نیست">
            اتصال به سرور برقرار نشد. ({String(info.error.message)})
          </Alert>
        )}
        {info.data && (
          <Stack gap={6}>
            <Group gap="xs">
              <Badge color="green">Backend UP</Badge>
              <Badge variant="light" dir="ltr">v{info.data.version}</Badge>
            </Group>
            <Text>
              منطقه‌ی زمانی پیش‌فرض: <span dir="ltr">{info.data.defaultTimezone}</span>
            </Text>
            <Text>
              زمان محلی: <span dir="ltr">{info.data.localTimeInDefaultZone.replace('T', ' ').slice(0, 16)}</span>
            </Text>
            <Text>
              AI provider: <span dir="ltr">{info.data.aiProvider}</span>{' '}
              {info.data.aiProvider === 'none' && '(طبق ADR-0009: بدون هزینه‌ی API)'}
            </Text>
          </Stack>
        )}
      </Card>
    </Stack>
  );
}
