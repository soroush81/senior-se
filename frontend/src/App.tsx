import { ActionIcon, AppShell, Burger, Button, Center, Group, Loader, NavLink, ScrollArea, Text, Title, useMantineColorScheme } from '@mantine/core';
import { useDisclosure } from '@mantine/hooks';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { lazy, Suspense, useEffect } from 'react';
import { NavLink as RouterNavLink, Route, Routes } from 'react-router';
import { fetchMe, logout, type Me } from './api';
import { LoginPage } from './auth/LoginPage';
import { ComingSoonPage } from './pages/ComingSoonPage';
import { HomePage } from './pages/HomePage';
import { LessonsPage } from './pages/LessonsPage';
import { RoadmapPage } from './pages/RoadmapPage';
import { SettingsPage } from './pages/SettingsPage';
import { sections } from './sections';
import { supabaseConfigured } from './supabase';

// Lesson rendering pulls in markdown, highlighting and (on demand) mermaid: load it only when opened.
const LessonPage = lazy(() => import('./pages/LessonPage').then((m) => ({ default: m.LessonPage })));

/** Decides between login and the app itself. */
export function App() {
  const queryClient = useQueryClient();
  const me = useQuery({ queryKey: ['me'], queryFn: fetchMe, retry: false, enabled: supabaseConfigured });

  if (!supabaseConfigured) {
    return (
      <Center mih="100vh" p="md">
        <Text>اتصال به Supabase تنظیم نشده است (VITE_SUPABASE_URL و VITE_SUPABASE_PUBLISHABLE_KEY در Vercel).</Text>
      </Center>
    );
  }
  const refreshMe = () => queryClient.invalidateQueries({ queryKey: ['me'] });

  if (me.isPending) {
    return (
      <Center mih="100vh">
        <Loader aria-label="در حال بارگذاری" />
      </Center>
    );
  }
  if (me.isError) {
    return (
      <Center mih="100vh" p="md">
        <Text>اتصال به Supabase برقرار نشد. ({me.error.message})</Text>
      </Center>
    );
  }
  if (me.data === null) {
    return <LoginPage onLoggedIn={refreshMe} />;
  }
  return <Shell me={me.data} />;
}

function Shell({ me }: { me: Me }) {
  const queryClient = useQueryClient();
  const [opened, { toggle, close }] = useDisclosure();
  const { colorScheme, setColorScheme, toggleColorScheme } = useMantineColorScheme();

  const savedTheme = me.preferences.theme;
  useEffect(() => {
    setColorScheme(savedTheme);
  }, [savedTheme, setColorScheme]);

  async function signOut() {
    await logout();
    queryClient.setQueryData(['me'], null);
  }

  return (
    <AppShell
      header={{ height: 56 }}
      navbar={{ width: 260, breakpoint: 'sm', collapsed: { mobile: !opened } }}
      padding="md"
    >
      <AppShell.Header>
        <Group h="100%" px="md" justify="space-between" wrap="nowrap">
          <Group gap="sm" wrap="nowrap">
            <Burger opened={opened} onClick={toggle} hiddenFrom="sm" size="sm" aria-label="منو" />
            <Title order={4} dir="ltr" visibleFrom="xs">Engineering Growth Academy</Title>
            <Title order={4} dir="ltr" hiddenFrom="xs">EGA</Title>
          </Group>
          <Group gap="xs" wrap="nowrap">
            <ActionIcon
              variant="default"
              size="lg"
              onClick={toggleColorScheme}
              aria-label={colorScheme === 'dark' ? 'تم روشن' : 'تم تیره'}
            >
              <Text size="sm" aria-hidden>{colorScheme === 'dark' ? '☀' : '☾'}</Text>
            </ActionIcon>
            <Button variant="default" size="xs" h={34} onClick={signOut}>خروج</Button>
          </Group>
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
          <Route path="/" element={<HomePage me={me} />} />
          <Route path="/settings" element={<SettingsPage me={me} />} />
          <Route path="/roadmap" element={<RoadmapPage me={me} />} />
          <Route path="/lessons" element={<LessonsPage me={me} />} />
          <Route
            path="/lessons/:dayNo"
            element={<Suspense fallback={<Loader aria-label="در حال بارگذاری" />}><LessonPage /></Suspense>}
          />
          {sections
            .filter((s) => !['/', '/settings', '/roadmap', '/lessons'].includes(s.path))
            .map((s) => (
              <Route key={s.path} path={s.path} element={<ComingSoonPage section={s} />} />
            ))}
          <Route path="*" element={<Text>صفحه پیدا نشد.</Text>} />
        </Routes>
      </AppShell.Main>
    </AppShell>
  );
}
