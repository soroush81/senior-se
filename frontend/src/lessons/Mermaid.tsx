import { Code, Loader, useComputedColorScheme } from '@mantine/core';
import { useEffect, useId, useState } from 'react';

type State = { svg: string } | { error: true } | null;

/** Renders a mermaid diagram. The mermaid library (large) is loaded only when a lesson has a diagram. */
export function Mermaid({ chart }: { chart: string }) {
  const id = `mermaid-${useId().replace(/[^A-Za-z0-9]/g, '')}`;
  const scheme = useComputedColorScheme('light');
  const [state, setState] = useState<State>(null);

  useEffect(() => {
    let cancelled = false;
    import('mermaid')
      .then(async ({ default: mermaid }) => {
        mermaid.initialize({ startOnLoad: false, securityLevel: 'strict', theme: scheme === 'dark' ? 'dark' : 'default' });
        const { svg } = await mermaid.render(id, chart);
        if (!cancelled) setState({ svg });
      })
      .catch(() => {
        if (!cancelled) setState({ error: true });
      });
    return () => {
      cancelled = true;
    };
  }, [chart, id, scheme]);

  if (state == null) return <Loader size="sm" aria-label="در حال رسم نمودار" />;
  if ('error' in state) return <Code block dir="ltr">{chart}</Code>;
  // mermaid sanitizes its own SVG output when securityLevel is "strict".
  return (
    <div
      dir="ltr"
      role="img"
      style={{ overflowX: 'auto', textAlign: 'center' }}
      dangerouslySetInnerHTML={{ __html: state.svg }}
    />
  );
}
