# Security Design

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

Target checklist: OWASP ASVS 4.0 Level 2 (relevant sections); OWASP Top 10 reviewed per milestone.

## 1. Authentication & sessions (ADR-0007)
- Email + password; **Argon2id** (Spring Security `Argon2PasswordEncoder`, tuned to ~200–500 ms); min length 12, breached-password check optional offline list.
- Server-side sessions (Spring Session JDBC); cookie `HttpOnly; Secure; SameSite=Lax; Path=/`; session id rotated on login; idle 8 h, absolute 14 d; logout invalidates server-side.
- Login rate limit: 5 failures / 15 min per account + per IP. *Implemented (M1) as a small in-memory sliding window (`LoginAttemptLimiter`) instead of Bucket4j: one dependency less, same behavior for a single instance; state resets on restart. Move to a DB-backed limiter if the app is ever scaled out.*
- Optional TOTP 2FA (post-MVP).
- Bootstrap admin from env; forced password change at first login.

## 2. Authorization
- Every query scoped by `user_id` from the security context (never from request body). Repository methods take `UserId`.
- Resource not owned → 404. Admin endpoints require `ROLE_ADMIN`.
- Tests: an "other user" fixture in every API integration test class.

## 3. CSRF, CORS, headers
- Spring Security CSRF with `CookieCsrfTokenRepository` (SPA reads `XSRF-TOKEN`, sends `X-XSRF-TOKEN`); webhook endpoint excluded (secret-token protected instead).
- Same-origin deployment → CORS disabled.
- Headers: CSP (`default-src 'self'`; no inline scripts; Mermaid rendered client-side with strict config), HSTS (prod), `X-Content-Type-Options`, `Referrer-Policy: same-origin`, `frame-ancestors 'none'`.

## 4. Input validation & output encoding
- Bean Validation on all DTOs; size limits on text fields (mentor message ≤ 8k chars, submissions ≤ 50 KB).
- Markdown rendered with sanitization (no raw HTML); Mermaid `securityLevel: strict`; links rel=noopener.
- Telegram HTML parse mode with escaping; callback data signed/validated.
- SQL via JPA/parameterized queries only.

## 5. Secrets
- Only from env (`.env` locally, never committed; `.env.example` with placeholders) or Docker secrets in prod.
- Never sent to frontend; CI step greps built bundle and repo for token patterns (gitleaks).
- Logs: secret masking filter; Telegram token never appears in URLs we log (log method names only).

## 6. LLM-specific
- No side-effecting tools for the model; scores computed by code; structured outputs validated and clamped.
- User content delimited; system prompt not exposed via API.
- Data minimization: only learning data sent to the provider; no email/password/tokens in prompts.
- Provider data-use: documented in README so the owner knows what leaves the system.

## 7. Rate limiting
Login (above); mentor (per user: e.g., 60 msgs/hour + budget cap); Telegram inbound per chat; link-token creation (5/hour).

## 8. Audit logging
See DATABASE_DESIGN §5. *M1: IP and user agent are stored as HMAC-SHA256 (truncated) with a random per-installation key (`identity.installation_keys`), so they are comparable but not reversible. Failed logins record only the email domain. Append-only grants come with the separate DB roles (M14).* Sensitive operations audited; audit log append-only for the app role (no UPDATE/DELETE grant).

## 9. Data protection
- DB not exposed publicly (compose internal network); app DB user has least privilege (no DDL in prod; Flyway uses a separate migration user).
- Backups encrypted at rest (age/GPG) before leaving the host.
- Export and delete-my-data endpoints.

## 10. Supply chain
Dependabot/Renovate, OWASP Dependency-Check or `osv-scanner` in CI, pinned base images, non-root container user, SBOM (CycloneDX) generated in build.
