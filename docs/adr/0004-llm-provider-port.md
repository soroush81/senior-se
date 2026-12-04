# ADR-0004: Own LlmGateway port + Anthropic Java SDK adapter
Status: Proposed · Date: 2026-12-04

## Context
Need: streaming, structured outputs, prompt caching, adaptive thinking/effort, token & cost metering, budgets, provider configurability, testability.

## Decision
Define a small `LlmGateway` port in module `ai`; implement `AnthropicLlmGateway` with the official Anthropic Java SDK; decorators for metering, budget and logging; `FakeLlmGateway` for tests and key-less runs. Other providers (OpenAI-compatible) as additional adapters later.

## Alternatives
- Spring AI: multi-provider and Spring-idiomatic, but lowest-common-denominator API can lag provider features (cache control, effort, refusal fallbacks, batch API) and hides usage details we must meter.
- Raw HTTP: more code, no typed errors/retries.

## Consequences
+ Full access to provider features, precise cost tracking, easy fakes. − We maintain the adapter (~few hundred lines). Model ids and prices live in config, not code.
