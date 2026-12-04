# ADR-0006: Telegram as an isolated adapter; polling and webhook modes
Status: Proposed · Date: 2026-12-04

## Decision
Module `telegram` implements the channel-agnostic `NotificationChannel` and a command handler using a thin client over the official Bot API (no bot framework). Modes: long polling (local, no public URL) and webhook with secret token (deployed). Disabled → platform unaffected.

## Consequences
+ Core logic testable without Telegram; another channel (email, push) can be added. + Works locally without a public endpoint. − Webhook mode needs a public HTTPS host (cost, see DEPENDENCIES_AND_COSTS).
