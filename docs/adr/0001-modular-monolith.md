# ADR-0001: Modular monolith with Spring Modulith

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

Status: Proposed · Date: 2026-12-04

## Context
One developer, one learner, strongly related data (progress, evidence, notifications), need for transactional consistency, limited ops capacity. Spec prefers a modular monolith.

## Decision
One Spring Boot application, one PostgreSQL database (one schema per module). Boundaries enforced by Spring Modulith `ApplicationModules.verify()` in tests; inter-module communication via public `api` packages or domain events with the Modulith event publication registry (transactional outbox).

## Alternatives
- Microservices: independent deploys/scaling not needed; adds network failures, distributed transactions, ops cost.
- Unstructured monolith: fastest at first, but boundaries erode; no extraction path.

## Consequences
+ Simple deploy, ACID across modules, cheap refactoring. + Clear extraction path (radar, telegram).
− Discipline needed; one module's bug can take down the process; single scaling unit (fine at this scale).
