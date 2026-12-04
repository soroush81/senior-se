// Structural rules for the syllabus and lessons (docs/curriculum/LESSON_FORMAT.md). Facts are checked by reading
// the cited sources when a lesson is written; this only enforces what a machine can check.
import {
  LESSON_STATUSES, SESSION_KINDS,
  type LessonFile, type LoadedCurriculum, type Session, type SessionKind, type Topic,
} from './load.ts';

export const DOMAINS = new Set(['JAVA', 'SPRING', 'CS', 'DB', 'ARCH', 'DIST', 'SD', 'INFRA', 'PERF', 'SEC', 'LEAD']);
const VERSION = /^\d{4}\.\d{1,2}\.\d{1,3}$/;
const SLUG = /^[a-z]+\.[a-z0-9-]+$/;
const HOST = /^[a-z0-9.-]+\.[a-z]{2,}$/;
const ALLOWED_KINDS: Record<number, SessionKind[]> = {
  1: ['CORE', 'PROJECT', 'EXAM'], 2: ['CORE', 'PROJECT', 'EXAM'], 3: ['CORE', 'PROJECT', 'EXAM'],
  4: ['CORE', 'PROJECT', 'EXAM'], 5: ['CORE', 'PROJECT', 'EXAM'], 6: ['LAB', 'EXAM'], 7: ['REVIEW', 'EXAM'],
};
const MERMAID_TYPES = new Set(['flowchart', 'graph', 'sequenceDiagram', 'classDiagram', 'stateDiagram',
  'stateDiagram-v2', 'erDiagram', 'gantt', 'pie', 'mindmap', 'timeline', 'C4Context', 'C4Container',
  'C4Component', 'C4Dynamic', 'quadrantChart', 'xychart-beta', 'block-beta']);
const FIRST_PART = 1;
const LAST_PART = 13;
const REFERENCES_PART = 12;

const isBlank = (s: string | undefined) => s == null || s.trim() === '';

export const persianToInt = (digits: string) =>
  [...digits].reduce((n, c) => n * 10 + (c.charCodeAt(0) - '۰'.charCodeAt(0)), 0);

export function validate(c: LoadedCurriculum): string[] {
  const errors = [...c.problems];
  const { manifest } = c;
  if (!VERSION.test(manifest.version)) errors.push(`curriculum.yaml: version must look like YYYY.M.N, was ${manifest.version}`);
  if (manifest.weeks !== 52 || manifest.daysPerWeek !== 7) errors.push('curriculum.yaml: expected 52 weeks × 7 days');

  if (c.sourceHosts.length === 0) errors.push('sources.yaml: at least one allowed host is required');
  for (const h of c.sourceHosts) if (!HOST.test(h)) errors.push(`sources.yaml: invalid host ${h}`);

  const topics = new Map<string, Topic>();
  for (const t of c.topics) {
    if (!SLUG.test(t.slug)) {
      errors.push(`topics: invalid slug ${t.slug}`);
      continue;
    }
    if (topics.has(t.slug)) errors.push(`topics: duplicate slug ${t.slug}`);
    topics.set(t.slug, t);
    if (!DOMAINS.has(t.domain)) errors.push(`topics: ${t.slug} has unknown domain ${t.domain}`);
    if (t.level < 1 || t.level > 5) errors.push(`topics: ${t.slug} level must be 1..5`);
    if (isBlank(t.title)) errors.push(`topics: ${t.slug} has no title`);
  }
  for (const t of c.topics) {
    for (const r of t.requires ?? []) if (!topics.has(r)) errors.push(`topics: ${t.slug} requires unknown topic ${r}`);
  }
  const cycle = findCycle(topics);
  if (cycle) errors.push(`topics: prerequisite cycle ${cycle}`);

  let expectedWeek = 1;
  c.months.forEach((m, i) => {
    const where = `month ${m.month}`;
    if (m.month !== i + 1) errors.push(`${where}: months must be 1..12 in order`);
    if (isBlank(m.slug) || isBlank(m.title) || isBlank(m.titleFa)) errors.push(`${where}: slug, title and titleFa are required`);
    if (m.difficulty < 1 || m.difficulty > 5) errors.push(`${where}: difficulty must be 1..5`);
    for (const [domain, level] of Object.entries(m.targets)) {
      if (!DOMAINS.has(domain) || level < 0 || level > 5) errors.push(`${where}: invalid target ${domain}=${level}`);
    }
    if (m.weeks.length === 0) errors.push(`${where}: no weeks`);
    for (const w of m.weeks) {
      const wk = `week ${w.week}`;
      if (w.week !== expectedWeek) errors.push(`${wk}: expected week ${expectedWeek} (weeks must be contiguous)`);
      expectedWeek = w.week + 1;
      if (isBlank(w.theme)) errors.push(`${wk}: theme is required`);
      if (w.sessions.length !== 7) {
        errors.push(`${wk}: must have exactly 7 sessions`);
        continue;
      }
      w.sessions.forEach((s, d) => {
        validateSession(s, d + 1, wk, topics, errors);
        const lesson = s.lesson ? c.lessons.get(s.lesson) : undefined;
        if (lesson) validateLesson(lesson, s, topics, new Set(c.sourceHosts), errors);
      });
    }
  });
  if (c.months.length !== 12) errors.push(`expected 12 months, found ${c.months.length}`);
  if (expectedWeek !== 53) errors.push(`expected weeks 1..52, last week was ${expectedWeek - 1}`);
  return errors;
}

function validateSession(s: Session, expectedDay: number, wk: string, topics: Map<string, Topic>, errors: string[]) {
  const where = `${wk} day ${expectedDay}`;
  if (s.day !== expectedDay) errors.push(`${where}: day must be ${expectedDay}, was ${s.day}`);
  if (!SESSION_KINDS.includes(s.kind)) {
    errors.push(`${where}: unknown kind ${s.kind}`);
  } else if (!ALLOWED_KINDS[expectedDay].includes(s.kind)) {
    errors.push(`${where}: kind ${s.kind} not allowed (allowed: ${ALLOWED_KINDS[expectedDay].join(', ')})`);
  }
  if (isBlank(s.title)) errors.push(`${where}: title is required`);
  const seen = new Set<string>();
  for (const t of s.topics ?? []) {
    if (!topics.has(t)) errors.push(`${where}: unknown topic ${t}`);
    if (seen.has(t)) errors.push(`${where}: duplicate topic ${t}`);
    seen.add(t);
  }
  if (s.kind === 'CORE' && (s.topics ?? []).length === 0) errors.push(`${where}: CORE sessions need at least one topic`);
  if (s.estMinutes != null && (s.estMinutes < 15 || s.estMinutes > 240)) errors.push(`${where}: estMinutes must be 15..240`);
  if (s.difficulty != null && (s.difficulty < 1 || s.difficulty > 5)) errors.push(`${where}: difficulty must be 1..5`);
}

/** URLs in text, without trailing punctuation. */
export function urls(text: string): Set<string> {
  const out = new Set<string>();
  for (const match of text.matchAll(/https?:\/\/[^\s)>\]"'`]+/g)) out.add(match[0].replace(/[.,،;]+$/, ''));
  return out;
}

/** Text of "## N." up to the next "## " heading, or null. */
export function section(body: string, number: number): string | null {
  for (const h of body.matchAll(/^## ([۰-۹]+)\./gm)) {
    if (persianToInt(h[1]) === number) {
      const start = h.index + h[0].length;
      const next = body.indexOf('\n## ', start);
      return body.slice(start, next < 0 ? body.length : next);
    }
  }
  return null;
}

function hostOf(url: string): string | null {
  try {
    return new URL(url).hostname;
  } catch {
    return null;
  }
}

function validateLesson(lesson: LessonFile, session: Session, topics: Map<string, Topic>, hosts: Set<string>, errors: string[]) {
  const where = `lesson ${lesson.ref}`;
  const m = lesson.meta;
  const expectedId = lesson.ref.slice(0, 11).replaceAll('/', '-');
  if (m.id !== expectedId) errors.push(`${where}: id must be ${expectedId}, was ${m.id}`);
  if (isBlank(m.title)) errors.push(`${where}: title is required`);
  if (m.kind !== session.kind) errors.push(`${where}: kind ${m.kind} differs from the session kind ${session.kind}`);
  if (!LESSON_STATUSES.includes(m.status)) errors.push(`${where}: status must be DRAFT, VALIDATED or REVIEWED`);
  if (m.status !== 'DRAFT' && isBlank(m.statusNote)) errors.push(`${where}: statusNote must say how the lesson was validated`);
  if (m.difficulty < 1 || m.difficulty > 5) errors.push(`${where}: difficulty must be 1..5`);
  if (m.minutes < 15 || m.minutes > 240) errors.push(`${where}: minutes must be 15..240`);
  for (const t of m.topics) if (!topics.has(t)) errors.push(`${where}: unknown topic ${t}`);
  const sessionTopics = new Set(session.topics ?? []);
  if (m.topics.length !== sessionTopics.size || !m.topics.every((t) => sessionTopics.has(t))) {
    errors.push(`${where}: topics [${m.topics.join(', ')}] differ from the session's [${[...sessionTopics].join(', ')}]`);
  }
  if (!lesson.body.trimStart().startsWith('# ')) errors.push(`${where}: body must start with a '# ' title`);
  // No coding track (owner decision 2026-12-04): lessons teach design on paper.
  if ((m.code ?? []).length > 0 || /\]\(code\//.test(lesson.body)) errors.push(`${where}: lessons have no code files`);

  const declared = new Set<string>();
  for (const r of m.references) {
    if (isBlank(r.title) || isBlank(r.url)) continue;
    declared.add(r.url);
    const host = hostOf(r.url);
    if (!host || !r.url.startsWith('https://')) errors.push(`${where}: reference must be an https URL: ${r.url}`);
    else if (!hosts.has(host)) errors.push(`${where}: reference host not in sources.yaml: ${host}`);
  }
  const inBody = urls(lesson.body);
  for (const u of inBody) if (!declared.has(u)) errors.push(`${where}: URL in the text is not a declared reference: ${u}`);
  for (const u of declared) if (!inBody.has(u)) errors.push(`${where}: declared reference is not cited in the text: ${u}`);

  for (const mm of lesson.body.matchAll(/^```mermaid\r?\n([\s\S]*?)^```/gm)) {
    const first = mm[1].trim().split(/\s+/, 1)[0];
    if (!MERMAID_TYPES.has(first)) errors.push(`${where}: unknown Mermaid diagram type '${first}'`);
  }

  if (session.kind === 'CORE') {
    const numbers = [...lesson.body.matchAll(/^## ([۰-۹]+)\./gm)].map((h) => persianToInt(h[1]));
    const parts = numbers.filter((n) => n >= FIRST_PART && n <= LAST_PART);
    const expected = Array.from({ length: LAST_PART - FIRST_PART + 1 }, (_, i) => FIRST_PART + i);
    if (parts.join(',') !== expected.join(',')) {
      errors.push(`${where}: CORE lessons need sections ## ۱. .. ## ۱۳. once each, in order; found [${numbers.join(', ')}]`);
    }
    if (m.status !== 'DRAFT' && m.references.length < 2) errors.push(`${where}: a validated CORE lesson needs at least 2 references`);
    const refs = section(lesson.body, REFERENCES_PART);
    if (refs != null) {
      for (const r of m.references) if (!refs.includes(r.url)) errors.push(`${where}: reference missing from section ۱۲: ${r.url}`);
    }
  }
}

/** Depth-first search for a cycle in the prerequisite graph; returns it as "a -> b -> a". */
function findCycle(topics: Map<string, Topic>): string | null {
  const state = new Map<string, 1 | 2>();
  const dfs = (slug: string, path: string[]): string | null => {
    const s = state.get(slug);
    if (s === 2) return null;
    if (s === 1) return [...path.slice(path.indexOf(slug)), slug].join(' -> ');
    state.set(slug, 1);
    path.push(slug);
    for (const r of topics.get(slug)?.requires ?? []) {
      if (topics.has(r)) {
        const found = dfs(r, path);
        if (found) return found;
      }
    }
    path.pop();
    state.set(slug, 2);
    return null;
  };
  for (const slug of topics.keys()) {
    const found = dfs(slug, []);
    if (found) return found;
  }
  return null;
}
