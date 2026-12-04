import { ActionIcon, AppShell, Burger, Group, NavLink, ScrollArea, Text, Title, useMantineColorScheme } from '@mantine/core';
import { useDisclosure } from '@mantine/hooks';
import { NavLink as RouterNavLink, Route, Routes } from 'react-router';
import { ComingSoonPage } from './pages/ComingSoonPage';
import { HomePage } from './pages/HomePage';
import { sections } from './sections';

export function App() {
  const [opened, { toggle, close }] = useDisclosure();
  const { colorScheme, toggleColorScheme } = useMantineColorScheme();

  return (
    <AppShell
      header={{ height: 56 }}
      navbar={{ width: 260, breakpoint: 'sm', collapsed: { mobile: !opened } }}
      padding="md"
    >
      <AppShell.Header>
        <Group h="100%" px="md" justify="space-between">
          <Group gap="sm">
            <Burger opened={opened} onClick={toggle} hiddenFrom="sm" size="sm" aria-label="منو" />
            <Title order={4} dir="ltr">Engineering Growth Academy</Title>
          </Group>
          <ActionIcon
            variant="default"
            size="lg"
            onClick={toggleColorScheme}
            aria-label={colorScheme === 'dark' ? 'تم روشن' : 'تم تیره'}
          >
            <Text size="sm" aria-hidden>{colorScheme === 'dark' ? '☀' : '☾'}</Text>
          </ActionIcon>
        </Group>
      </AppShell.Header>

      <AppShell.Navbar p="xs">
        <ScrollArea>
          <nav aria-label="بخش‌ها">
            {sections.map((s) => (
              <NavLink
                key={s.path}
                component={RouterNavLink}
                to={s.path}
                end={s.path === '/' || s.path === '/settings'}
                label={s.title}
                description={<span dir="ltr">{s.term}</span>}
                onClick={close}
              />
            ))}
          </nav>
        </ScrollArea>
      </AppShell.Navbar>

      <AppShell.Main>
        <Routes>
          <Route path="/" element={<HomePage />} />
          {sections
            .filter((s) => s.path !== '/')
            .map((s) => (
              <Route key={s.path} path={s.path} element={<ComingSoonPage section={s} />} />
            ))}
          <Route path="*" element={<Text>صفحه پیدا نشد.</Text>} />
        </Routes>
      </AppShell.Main>
    </AppShell>
  );
}
