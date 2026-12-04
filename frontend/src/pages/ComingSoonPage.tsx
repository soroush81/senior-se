import { Badge, Stack, Text, Title } from '@mantine/core';
import type { Section } from '../sections';

export function ComingSoonPage({ section }: { section: Section }) {
  return (
    <Stack gap="sm">
      <Title order={2}>{section.title}</Title>
      <Text c="dimmed" dir="ltr" ta="right">{section.term}</Text>
      <Text>
        این بخش هنوز ساخته نشده است. <Badge variant="light">{section.milestone}</Badge>
      </Text>
    </Stack>
  );
}
