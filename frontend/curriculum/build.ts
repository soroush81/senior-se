// Validates ../curriculum and writes the static data the web app reads:
//   <out>/curriculum.json      roadmap (all 364 sessions)
//   <out>/lessons/<day>.json   one file per day, with the lesson if it is written
// Any validation problem fails the build, so a broken lesson never goes live.
// Usage: node curriculum/build.ts [--check] [--curriculum ../curriculum] [--out public/data]
import { mkdirSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { parseArgs } from 'node:util';
import type { CurriculumData, CurriculumPhase, LessonDay } from '../src/content.ts';
import { CurriculumError, loadCurriculum, type LoadedCurriculum } from './load.ts';
import { validate } from './validate.ts';

export function toData(c: LoadedCurriculum): { curriculum: CurriculumData; days: LessonDay[] } {
  const days: LessonDay[] = [];
  const phases: CurriculumPhase[] = c.months.map((m) => ({
    month: m.month,
    slug: m.slug,
    title: m.title,
    titleFa: m.titleFa,
    difficulty: m.difficulty,
    objectives: m.objectives,
    targets: m.targets,
    project: m.project ?? null,
    weeks: m.weeks.map((w) => ({
      week: w.week,
      theme: w.theme,
      sessions: w.sessions.map((s) => {
        const dayNo = (w.week - 1) * 7 + s.day;
        const lesson = s.lesson ? c.lessons.get(s.lesson) : undefined;
        days.push({
          dayNo,
          weekNo: w.week,
          dayOfWeek: s.day,
          kind: s.kind,
          sessionTitle: s.title,
          topics: s.topics ?? [],
          lesson: lesson
            ? {
                ref: lesson.ref,
                title: lesson.meta.title,
                status: lesson.meta.status,
                statusNote: lesson.meta.statusNote ?? null,
                difficulty: lesson.meta.difficulty,
                minutes: lesson.meta.minutes,
                bodyMd: lesson.body,
                references: lesson.meta.references,
              }
            : null,
          previousDay: dayNo > 1 ? dayNo - 1 : null,
          nextDay: dayNo < 364 ? dayNo + 1 : null,
        });
        return {
          dayNo,
          dayOfWeek: s.day,
          kind: s.kind,
          title: s.title,
          estMinutes: s.estMinutes ?? 60,
          difficulty: s.difficulty ?? m.difficulty,
          lessonRef: s.lesson ?? null,
          contentStatus: lesson ? lesson.meta.status : 'SYLLABUS',
          topics: s.topics ?? [],
        };
      }),
    })),
  }));
  return { curriculum: { version: c.manifest.version, phases }, days };
}

function main() {
  const { values } = parseArgs({
    options: {
      check: { type: 'boolean', default: false },
      curriculum: { type: 'string', default: '../curriculum' },
      out: { type: 'string', default: 'public/data' },
    },
  });
  let c: LoadedCurriculum;
  try {
    c = loadCurriculum(values.curriculum!);
  } catch (e) {
    const problems = e instanceof CurriculumError ? e.problems : [String(e)];
    console.error(`Curriculum cannot be read:\n- ${problems.join('\n- ')}`);
    process.exit(1);
  }
  const errors = validate(c);
  if (errors.length > 0) {
    console.error(`Curriculum ${c.manifest.version} has ${errors.length} problem(s):\n- ${errors.join('\n- ')}`);
    process.exit(1);
  }
  const { curriculum, days } = toData(c);
  const sessions = days.length;
  const lessons = days.filter((d) => d.lesson).length;
  if (!values.check) {
    rmSync(values.out!, { recursive: true, force: true });
    mkdirSync(join(values.out!, 'lessons'), { recursive: true });
    writeFileSync(join(values.out!, 'curriculum.json'), JSON.stringify(curriculum));
    for (const d of days) writeFileSync(join(values.out!, 'lessons', `${d.dayNo}.json`), JSON.stringify(d));
  }
  console.log(`Curriculum ${c.manifest.version}: valid, ${sessions} sessions, ${lessons} lessons, ${c.topics.length} topics`
    + (values.check ? '' : ` → ${values.out}`));
}

if (import.meta.main ?? process.argv[1]?.endsWith('build.ts')) main();
