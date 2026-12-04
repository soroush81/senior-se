import { Card, Center, Stack, Text, Title } from '@mantine/core';
import { ChangePasswordForm } from './ChangePasswordForm';

export function ForcedPasswordChange({ onChanged }: { onChanged: () => void }) {
  return (
    <Center mih="100vh" p="md">
      <Card withBorder radius="md" p="xl" w="100%" maw={420}>
        <Stack>
          <Title order={3}>تغییر رمز اولیه</Title>
          <Text c="dimmed" size="sm">
            این اولین ورود است. قبل از ادامه، رمز اولیه را با یک رمز جدید عوض کن.
          </Text>
          <ChangePasswordForm onChanged={onChanged} />
        </Stack>
      </Card>
    </Center>
  );
}
