/** The 14 sections from the spec (§13). `milestone` = when the section becomes functional. */
export interface Section {
  path: string;
  title: string;
  term: string;
  milestone: string;
}

export const sections: Section[] = [
  { path: '/', title: 'داشبورد', term: 'Dashboard', milestone: 'M4' },
  { path: '/roadmap', title: 'نقشه‌ی راه', term: 'Learning Roadmap', milestone: 'M2' },
  { path: '/lessons', title: 'درس‌های روزانه', term: 'Daily Lessons', milestone: 'M3' },
  { path: '/system-design', title: 'آزمایشگاه System Design', term: 'System Design Lab', milestone: 'M9' },
  { path: '/architecture', title: 'آزمایشگاه Architecture', term: 'Architecture Lab', milestone: 'M10' },
  { path: '/exercises', title: 'تمرین‌های کدنویسی', term: 'Coding Exercises', milestone: 'M5' },
  { path: '/mentor', title: 'منتور', term: 'AI Mentor', milestone: 'M6' },
  { path: '/radar', title: 'رادار مهندسی', term: 'Engineering Radar', milestone: 'M11' },
  { path: '/projects', title: 'پروژه‌ها', term: 'Projects', milestone: 'M12' },
  { path: '/knowledge', title: 'پایگاه دانش', term: 'Knowledge Base', milestone: 'M13' },
  { path: '/assessments', title: 'ارزیابی‌ها', term: 'Assessments', milestone: 'M12' },
  { path: '/analytics', title: 'تحلیل پیشرفت', term: 'Progress Analytics', milestone: 'M13' },
  { path: '/settings/telegram', title: 'تنظیمات Telegram', term: 'Telegram Settings', milestone: 'M7' },
  { path: '/settings', title: 'تنظیمات', term: 'General Settings', milestone: 'M1' },
];
