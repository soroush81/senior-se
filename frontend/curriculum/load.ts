// Reads curriculum.yaml, the files it lists and every lesson a session links to (curriculum-as-code, ADR-0005).
// Shapes are checked strictly: unknown keys and wrong types are reported, not ignored.
import { createHash } from 'node:crypto';
import { existsSync, readFileSync } from 'node:fs';
import { relative, resolve, sep } from 'node:path';
import { parse } from 'yaml';

export type SessionKind = 'CORE' | 'LAB' | 'REVIEW' | 'EXAM' | 'PROJECT';
export const SESSION_KINDS: SessionKind[] = ['CORE', 'LAB', 'REVIEW', 'EXAM', 'PROJECT'];
export type LessonStatus = 'DRAFT' | 'VALIDATED' | 'REVIEWED';
export const LESSON_STATUSES: LessonStatus[] = ['DRAFT', 'VALIDATED', 'REVIEWED'];

export interface Manifest {
  version: string;
  title: string;
  weeks: number;
  daysPerWeek: number;
  months: string[];
  topics: string;
  sources: string;
}

export interface Session {
  day: number;
  kind: SessionKind;
  title: string;
  topics?: string[];
  lesson?: string;
  estMinutes?: number;
  difficulty?: number;
}

export interface Week {
  week: number;
  theme: string;
  sessions: Session[];
}

export interface Month {
  month: number;
  slug: string;
  title: string;
  titleFa: string;
  difficulty: number;
  objectives: string[];
  targets: Record<string, number>;
  project?: string;
  weeks: Week[];
}

export interface Topic {
  slug: string;
  domain: string;
  title: string;
  level: number;
  requires?: string[];
}

export interface Reference {
  title: string;
  url: string;
}

export interface LessonMeta {
  id: string;
  title: string;
  kind: SessionKind;
  status: LessonStatus;
  statusNote?: string;
  difficulty: number;
  minutes: number;
  topics: string[];
  code?: string[];
  references: Reference[];
}

export interface LessonFile {
  ref: string;
  meta: LessonMeta;
  body: string;
}

export interface LoadedCurriculum {
  manifest: Manifest;
  months: Month[];
  topics: Topic[];
  sourceHosts: string[];
  lessons: Map<string, LessonFile>;
  /** Problems found while loading (shape errors, missing files); validation adds the rest. */
  problems: string[];
  checksum: string;
}

export const LESSON_REF = /^m\d{2}\/w\d{2}\/d\d{2}-[a-z0-9-]+$/;
const FRONT_MATTER = /^---\r?\n([\s\S]*?)\r?\n---\r?\n/;

type Shape = Record<string, 'string' | 'number' | 'string[]' | 'object' | 'array' | 'numberMap' | 'any'>;

const SHAPES: Record<string, { required: Shape; optional?: Shape }> = {
  manifest: {
    required: { version: 'string', title: 'string', weeks: 'number', daysPerWeek: 'number', months: 'string[]', topics: 'string', sources: 'string' },
  },
  month: {
    required: { month: 'number', slug: 'string', title: 'string', titleFa: 'string', difficulty: 'number', objectives: 'string[]', targets: 'numberMap', weeks: 'array' },
    optional: { project: 'string' },
  },
  week: { required: { week: 'number', theme: 'string', sessions: 'array' } },
  session: {
    required: { day: 'number', kind: 'string', title: 'string' },
    optional: { topics: 'string[]', lesson: 'string', estMinutes: 'number', difficulty: 'number' },
  },
  topicsFile: { required: { topics: 'array' } },
  topic: {
    required: { slug: 'string', domain: 'string', title: 'string', level: 'number' },
    optional: { requires: 'string[]' },
  },
  sourcesFile: { required: { hosts: 'string[]' } },
  lessonMeta: {
    required: { id: 'string', title: 'string', kind: 'string', status: 'string', difficulty: 'number', minutes: 'number', topics: 'string[]', references: 'array' },
    optional: { statusNote: 'string', code: 'string[]' },
  },
  reference: { required: { title: 'string', url: 'string' } },
};

function typeOk(value: unknown, type: Shape[string]): boolean {
  switch (type) {
    case 'string': return typeof value === 'string';
    case 'number': return typeof value === 'number' && Number.isFinite(value);
    case 'string[]': return Array.isArray(value) && value.every((v) => typeof v === 'string');
    case 'array': return Array.isArray(value);
    case 'object': return typeof value === 'object' && value !== null && !Array.isArray(value);
    case 'numberMap':
      return typeof value === 'object' && value !== null && !Array.isArray(value)
        && Object.values(value).every((v) => typeof v === 'number');
    default: return true;
  }
}

/** Reports unknown keys, missing required keys and wrong types. Returns false if `value` is not an object. */
function checkShape(value: unknown, shape: string, where: string, problems: string[]): boolean {
  if (typeof value !== 'object' || value === null || Array.isArray(value)) {
    problems.push(`${where}: expected a mapping`);
    return false;
  }
  const { required, optional = {} } = SHAPES[shape];
  const obj = value as Record<string, unknown>;
  for (const key of Object.keys(obj)) {
    if (!(key in required) && !(key in optional)) problems.push(`${where}: unknown key '${key}'`);
  }
  let ok = true;
  for (const [key, type] of Object.entries(required)) {
    if (obj[key] === undefined || obj[key] === null) {
      problems.push(`${where}: '${key}' is required`);
      ok = false;
    } else if (!typeOk(obj[key], type)) {
      problems.push(`${where}: '${key}' must be ${type}`);
      ok = false;
    }
  }
  for (const [key, type] of Object.entries(optional)) {
    if (obj[key] !== undefined && obj[key] !== null && !typeOk(obj[key], type)) {
      problems.push(`${where}: '${key}' must be ${type}`);
      ok = false;
    }
  }
  return ok;
}

/** Thrown when the curriculum can't be read at all (missing manifest, YAML syntax error). */
export class CurriculumError extends Error {
  readonly problems: string[];

  constructor(problems: string[]) {
    super(problems.join('\n'));
    this.problems = problems;
  }
}

export function loadCurriculum(dir: string): LoadedCurriculum {
  const root = resolve(dir);
  const hash = createHash('sha256');
  const problems: string[] = [];

  const readText = (rel: string): string | null => {
    const file = resolve(root, rel);
    const r = relative(root, file);
    if (r.startsWith('..') || r.startsWith(sep)) throw new CurriculumError([`${rel}: path leaves the curriculum directory`]);
    if (!existsSync(file)) return null;
    const text = readFileSync(file, 'utf8');
    hash.update(rel).update('\0').update(text).update('\0');
    return text;
  };
  const readYaml = (rel: string): unknown => {
    const text = readText(rel);
    if (text == null) throw new CurriculumError([`${rel}: file not found`]);
    try {
      return parse(text, { uniqueKeys: true, strict: true });
    } catch (e) {
      throw new CurriculumError([`${rel}: ${(e as Error).message.split('\n')[0]}`]);
    }
  };

  const manifest = readYaml('curriculum.yaml');
  if (!checkShape(manifest, 'manifest', 'curriculum.yaml', problems)) throw new CurriculumError(problems);
  const m = manifest as Manifest;

  const months: Month[] = [];
  for (const file of m.months) {
    const month = readYaml(file);
    if (!checkShape(month, 'month', file, problems)) continue;
    const mo = month as Month;
    const weeks: Week[] = [];
    for (const [wi, week] of mo.weeks.entries()) {
      const wWhere = `${file}: weeks[${wi}]`;
      if (!checkShape(week, 'week', wWhere, problems)) continue;
      const w = week as Week;
      const sessions: Session[] = [];
      for (const [si, s] of w.sessions.entries()) {
        if (checkShape(s, 'session', `${file}: week ${w.week} sessions[${si}]`, problems)) sessions.push(s as Session);
      }
      weeks.push({ ...w, sessions });
    }
    months.push({ ...mo, weeks });
  }

  const topicsFile = readYaml(m.topics);
  const topics: Topic[] = [];
  if (checkShape(topicsFile, 'topicsFile', m.topics, problems)) {
    for (const [i, t] of (topicsFile as { topics: unknown[] }).topics.entries()) {
      if (checkShape(t, 'topic', `${m.topics}: topics[${i}]`, problems)) topics.push(t as Topic);
    }
  }
  const sourcesFile = readYaml(m.sources);
  const sourceHosts = checkShape(sourcesFile, 'sourcesFile', m.sources, problems)
    ? (sourcesFile as { hosts: string[] }).hosts
    : [];

  const lessons = new Map<string, LessonFile>();
  for (const mo of months) {
    for (const w of mo.weeks) {
      for (const s of w.sessions) {
        if (!s.lesson || lessons.has(s.lesson)) continue;
        if (!LESSON_REF.test(s.lesson)) {
          problems.push(`week ${w.week} day ${s.day}: lesson ref must look like m01/w01/d01-slug, was ${s.lesson}`);
          continue;
        }
        const lesson = loadLesson(s.lesson, readText, problems);
        if (lesson) lessons.set(s.lesson, lesson);
      }
    }
  }

  return { manifest: m, months, topics, sourceHosts, lessons, problems, checksum: hash.digest('hex') };
}

function loadLesson(ref: string, readText: (rel: string) => string | null, problems: string[]): LessonFile | null {
  const path = `lessons/${ref}.md`;
  const text = readText(path);
  if (text == null) {
    problems.push(`lesson file not found: ${ref}.md`);
    return null;
  }
  const fm = FRONT_MATTER.exec(text);
  if (!fm) {
    problems.push(`${path}: missing YAML front matter (--- ... ---)`);
    return null;
  }
  let meta: unknown;
  try {
    meta = parse(fm[1], { uniqueKeys: true, strict: true });
  } catch (e) {
    problems.push(`${path}: front matter: ${(e as Error).message.split('\n')[0]}`);
    return null;
  }
  if (!checkShape(meta, 'lessonMeta', `${path}: front matter`, problems)) return null;
  const lm = meta as LessonMeta;
  for (const [i, r] of lm.references.entries()) checkShape(r, 'reference', `${path}: references[${i}]`, problems);
  return { ref, meta: lm, body: text.slice(fm[0].length) };
}
