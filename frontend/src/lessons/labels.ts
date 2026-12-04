import type { ContentStatus, SessionKind } from '../api';

export const kindLabel: Record<SessionKind, { label: string; color: string }> = {
  CORE: { label: 'درس', color: 'indigo' },
  LAB: { label: 'آزمایشگاه', color: 'teal' },
  REVIEW: { label: 'مرور', color: 'gray' },
  EXAM: { label: 'آزمون', color: 'red' },
  PROJECT: { label: 'پروژه', color: 'grape' },
};

/** Quality status shown on every lesson (AC-4.3): never hide that a lesson is unreviewed. */
export const statusLabel: Record<Exclude<ContentStatus, 'SYLLABUS'>, { label: string; color: string }> = {
  DRAFT: { label: 'پیش‌نویس', color: 'orange' },
  VALIDATED: { label: 'اعتبارسنجی‌شده', color: 'blue' },
  REVIEWED: { label: 'بازبینی‌شده', color: 'green' },
};

export const fa = new Intl.NumberFormat('fa-IR');

/** DOM id of the in-page code section for a lesson code file such as `code/GcDemo.java`. */
export const codeAnchorId = (path: string) => `lesson-${path.replace(/[^A-Za-z0-9]+/g, '-')}`;
