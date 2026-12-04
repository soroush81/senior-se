import { Anchor, Table, Typography } from '@mantine/core';
import 'highlight.js/styles/github-dark.css';
import type { ReactNode } from 'react';
import Markdown, { type Components } from 'react-markdown';
import rehypeHighlight from 'rehype-highlight';
import rehypeRaw from 'rehype-raw';
import rehypeSanitize from 'rehype-sanitize';
import remarkGfm from 'remark-gfm';
import { codeAnchorId } from './labels';
import { Mermaid } from './Mermaid';
import bash from 'highlight.js/lib/languages/bash';
import java from 'highlight.js/lib/languages/java';
import json from 'highlight.js/lib/languages/json';
import properties from 'highlight.js/lib/languages/properties';
import sql from 'highlight.js/lib/languages/sql';
import xml from 'highlight.js/lib/languages/xml';
import yaml from 'highlight.js/lib/languages/yaml';

/** Only the languages lessons use (keeps the lesson bundle small). */
const languages = { bash, java, json, properties, sql, xml, yaml };

function scrollToCode(path: string) {
  document.getElementById(codeAnchorId(path))?.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function textOf(children: ReactNode): string {
  if (typeof children === 'string') return children;
  if (Array.isArray(children)) return children.map(textOf).join('');
  return '';
}

const components: Components = {
  a: ({ href, children }) => {
    if (href?.startsWith('code/')) {
      return (
        <Anchor
          href={`#${codeAnchorId(href)}`}
          onClick={(e) => {
            e.preventDefault();
            scrollToCode(href);
          }}
        >
          {children}
        </Anchor>
      );
    }
    return (
      <Anchor href={href} target="_blank" rel="noopener noreferrer" dir="ltr" style={{ overflowWrap: 'anywhere' }}>
        {children}
      </Anchor>
    );
  },
  pre: ({ children }) => <pre dir="ltr">{children}</pre>,
  code: ({ className, children }) => {
    if (className?.includes('language-mermaid')) {
      return <Mermaid chart={textOf(children)} />;
    }
    return <code className={className} dir="ltr">{children}</code>;
  },
  table: ({ children }) => (
    <Table.ScrollContainer minWidth={480}>
      <Table withTableBorder withColumnBorders striped>{children}</Table>
    </Table.ScrollContainer>
  ),
};

/**
 * Renders lesson Markdown (GFM + the few raw HTML tags lessons use, such as details/summary).
 * Raw HTML goes through rehype-sanitize (GitHub's allowlist) before highlighting; mermaid blocks
 * are rendered by mermaid with securityLevel "strict".
 */
export function LessonMarkdown({ markdown }: { markdown: string }) {
  return (
    <Typography>
      <Markdown
        remarkPlugins={[remarkGfm]}
        rehypePlugins={[rehypeRaw, rehypeSanitize, [rehypeHighlight, { languages, plainText: ['mermaid', 'text'] }]]}
        components={components}
      >
        {markdown}
      </Markdown>
    </Typography>
  );
}
