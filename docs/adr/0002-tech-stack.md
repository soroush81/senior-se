# ADR-0002: Technology stack

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

Status: Proposed · Date: 2026-12-04

## Decision
- Backend: Java 25 (LTS), Spring Boot latest GA at M0 (version pinned and verified on spring.io at M0), Spring Security, Spring Data JPA (Hibernate), Spring Session JDBC, Flyway, Spring Modulith, springdoc-openapi, Micrometer. Maven build.
- DB: PostgreSQL 17.
- Frontend: React + TypeScript + Vite, Mantine (first-class RTL via DirectionProvider, dark mode, accessible components), React Router, TanStack Query, react-markdown + Shiki, Mermaid; Vitest + Testing Library; Playwright E2E.
- Infra: Docker, Docker Compose, GitHub Actions; Caddy as reverse proxy in prod.
- Tests: JUnit 5, Mockito, AssertJ, Testcontainers, WireMock, ArchUnit/Modulith.

## Why these alternatives were rejected
- shadcn/ui + Tailwind: excellent, but RTL needs more manual work; Mantine gives RTL + theming out of the box.
- Gradle: fine too; Maven chosen for familiarity in the Java/Spring market and simpler CI caching. Easy to change at M0 if you prefer Gradle.
- Next.js: SSR not needed for an authenticated single-user app; adds a Node server.

## Consequences
Learner's daily stack (Java/Spring) is also the platform's stack — the codebase itself is study material.
