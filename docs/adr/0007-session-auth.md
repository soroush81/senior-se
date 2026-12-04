# ADR-0007: Server-side session authentication
Status: Proposed · Date: 2026-12-04

## Decision
Same-origin SPA + Spring Security form-login-style JSON endpoint, server-side sessions in PostgreSQL (Spring Session JDBC), HttpOnly cookie, CSRF tokens.

## Alternatives
JWT in localStorage (XSS-exposed, hard revocation); OAuth2/OIDC with an external IdP (unneeded for one user; can be added later).

## Consequences
+ Simple revocation, no tokens in JS. − Needs CSRF protection (built in). Telegram uses account linking, not web sessions.
