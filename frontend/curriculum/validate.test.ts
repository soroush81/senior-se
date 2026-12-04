// @vitest-environment node
import { cpSync, mkdtempSync, readFileSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';
import { toData } from './build.ts';
import { CurriculumError, loadCurriculum } from './load.ts';
import { validate } from './validate.ts';

const REPO = join(import.meta.dirname, '../../curriculum');
const D02 = 'lessons/m01/w01/d02-requirements.md';

/** Copies the repository curriculum to a temp dir and applies `edit` to one file (which must change). */
function copyWith(file: string, edit: (s: string) => string): string {
  const dir = mkdtempSync(join(tmpdir(), 'curriculum-'));
  cpSync(REPO, dir, { recursive: true });
  const path = join(dir, file);
  const before = readFileSync(path, 'utf8');
  const after = edit(before);
  expect(after, `edit must change ${file}`).not.toBe(before);
  writeFileSync(path, after);
  return dir;
}

const problems = (file: string, edit: (s: string) => string) => validate(loadCurriculum(copyWith(file, edit)));

describe('curriculum validation', () => {
  it('accepts the repository curriculum', () => {
    const c = loadCurriculum(REPO);
    expect(validate(c)).toEqual([]);
    expect(c.lessons.size).toBeGreaterThanOrEqual(2);
    const { curriculum, days } = toData(c);
    expect(curriculum.phases).toHaveLength(12);
    expect(days).toHaveLength(364);
    expect(days.map((d) => d.dayNo)).toEqual(Array.from({ length: 364 }, (_, i) => i + 1));
    expect(days[0].lesson?.status).toBe('VALIDATED');
    expect(curriculum.phases[0].weeks[0].sessions[0].contentStatus).toBe('VALIDATED');
  });

  it('checksum is stable and changes with content', () => {
    expect(loadCurriculum(REPO).checksum).toBe(loadCurriculum(REPO).checksum);
    const changed = copyWith('syllabus/m05.yaml', (s) => s.replace('Architecture decision records', 'ADRs!'));
    expect(loadCurriculum(changed).checksum).not.toBe(loadCurriculum(REPO).checksum);
    const lessonEdit = copyWith(D02, (s) => s.replace('سؤال‌های روشن‌کننده', 'سؤال‌های روشن کننده'));
    expect(loadCurriculum(lessonEdit).checksum).not.toBe(loadCurriculum(REPO).checksum);
  });

  it('reports an unknown topic', () => {
    expect(problems('syllabus/m02.yaml', (s) => s.replace('topics: [db.acid]', 'topics: [db.nope]')))
      .toContainEqual(expect.stringContaining('unknown topic db.nope'));
  });

  it('reports a prerequisite cycle', () => {
    expect(problems('topics.yaml', (s) => s.replace(
      '{slug: db.acid, domain: DB, title: "ACID", level: 2}',
      '{slug: db.acid, domain: DB, title: "ACID", level: 2, requires: [db.isolation-levels]}',
    ))).toContainEqual(expect.stringContaining('prerequisite cycle'));
  });

  it('reports a wrong kind on day 6', () => {
    expect(problems('syllabus/m02.yaml', (s) => s.replace(
      '{day: 6, kind: LAB, title: "Lab: schema and indexes for a product catalog"',
      '{day: 6, kind: REVIEW, title: "Lab: schema and indexes for a product catalog"',
    ))).toContainEqual(expect.stringContaining('week 5 day 6: kind REVIEW not allowed'));
  });

  it('reports broken week order', () => {
    expect(problems('syllabus/m04.yaml', (s) => s.replace('week: 15', 'week: 16')))
      .toContainEqual(expect.stringContaining('week 16: expected week 15'));
  });

  it('reports unknown keys and wrong types', () => {
    expect(problems('syllabus/m06.yaml', (s) => s.replace('difficulty: 4', 'difficulty: 4\nunexpected: 1')))
      .toContainEqual(expect.stringContaining("unknown key 'unexpected'"));
    expect(problems('syllabus/m06.yaml', (s) => s.replace('difficulty: 4', 'difficulty: four')))
      .toContainEqual(expect.stringContaining("'difficulty' must be number"));
  });

  it('refuses unreadable YAML', () => {
    expect(() => loadCurriculum(copyWith('syllabus/m03.yaml', (s) => s.replace('weeks:', 'weeks: [')))).toThrow(CurriculumError);
  });

  it('reports a missing lesson file', () => {
    expect(problems('syllabus/m01.yaml', (s) => s.replace('lesson: m01/w01/d02-requirements', 'lesson: m01/w01/d02-missing')))
      .toContainEqual('lesson file not found: m01/w01/d02-missing.md');
  });
});

describe('lesson rules', () => {
  it('reports a URL that is not a declared reference', () => {
    expect(problems(D02, (s) => s.replace('## ۱۳. نکات کلیدی', 'See https://sre.google/extra\n\n## ۱۳. نکات کلیدی')))
      .toContainEqual(expect.stringContaining('not a declared reference: https://sre.google/extra'));
  });

  it('reports a reference on a host outside the allowlist', () => {
    expect(problems(D02, (s) => s.replaceAll('https://sre.google/sre-book/embracing-risk/', 'https://example.com/risk/')))
      .toContainEqual(expect.stringContaining('reference host not in sources.yaml: example.com'));
  });

  it('reports a missing lesson part', () => {
    expect(problems(D02, (s) => s.replace('## ۸. Trade-offها', '## Trade-offها')))
      .toContainEqual(expect.stringContaining('need sections ## ۱. .. ## ۱۳.'));
  });

  it('requires lesson topics to match the session', () => {
    expect(problems(D02, (s) => s.replace('topics: [sd.requirements]', 'topics: [sd.process]')))
      .toContainEqual(expect.stringContaining("differ from the session's"));
  });

  it('reports a lesson without front matter', () => {
    expect(problems(D02, (s) => s.slice(s.indexOf('\n---\n') + 5)))
      .toContainEqual(expect.stringContaining('missing YAML front matter'));
  });

  it('rejects code files (no coding track)', () => {
    expect(problems(D02, (s) => s.replace('## ۹. تمرین', 'See [it](code/X.java).\n\n## ۹. تمرین')))
      .toContainEqual(expect.stringContaining('lessons have no code files'));
  });

  it('rejects an unknown mermaid diagram type', () => {
    expect(problems('lessons/m01/w01/d01-what-is-system-design.md', (s) => s.replace('```mermaid\nflowchart LR', '```mermaid\nflowchartz LR')))
      .toContainEqual(expect.stringContaining("unknown Mermaid diagram type 'flowchartz'"));
  });

  it('requires a status note unless DRAFT', () => {
    expect(problems(D02, (s) => s.replace(/^statusNote: .*\n/m, '')))
      .toContainEqual(expect.stringContaining('statusNote must say'));
  });
});
