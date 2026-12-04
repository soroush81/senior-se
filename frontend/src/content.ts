// Shapes of the static curriculum data generated at build time by curriculum/build.ts
// (public/data/curriculum.json and public/data/lessons/<day>.json).

export type SessionKind = 'CORE' | 'LAB' | 'REVIEW' | 'EXAM' | 'PROJECT';
export type ContentStatus = 'SYLLABUS' | 'DRAFT' | 'VALIDATED' | 'REVIEWED';

export interface CurriculumSession {
  dayNo: number;
  dayOfWeek: number;
  kind: SessionKind;
  title: string;
  estMinutes: number;
  difficulty: number;
  lessonRef: string | null;
  contentStatus: ContentStatus;
  topics: string[];
}

export interface CurriculumWeek {
  week: number;
  theme: string;
  sessions: CurriculumSession[];
}

export interface CurriculumPhase {
  month: number;
  slug: string;
  title: string;
  titleFa: string;
  difficulty: number;
  objectives: string[];
  targets: Record<string, number>;
  project: string | null;
  weeks: CurriculumWeek[];
}

export interface CurriculumData {
  version: string;
  phases: CurriculumPhase[];
}

export interface LessonReference {
  title: string;
  url: string;
}

export interface Lesson {
  ref: string;
  title: string;
  status: Exclude<ContentStatus, 'SYLLABUS'>;
  statusNote: string | null;
  difficulty: number;
  minutes: number;
  bodyMd: string;
  references: LessonReference[];
}

export interface LessonDay {
  dayNo: number;
  weekNo: number;
  dayOfWeek: number;
  kind: SessionKind;
  sessionTitle: string;
  topics: string[];
  lesson: Lesson | null;
  previousDay: number | null;
  nextDay: number | null;
}

export const PROGRAM_DAYS = 364;
