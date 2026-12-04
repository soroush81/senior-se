# Telegram Integration Design

## 1. Principles
- Telegram is an **adapter**: module `telegram` implements `NotificationChannel` and an inbound command
  handler. Core modules never import Telegram classes. If Telegram is unavailable or not configured, the
  platform works unchanged (ADR-0006).
- Same backend, same DB, same mentor conversations — no separate state.
- Official Telegram Bot API over HTTPS (`https://api.telegram.org/bot<token>/<method>`), called with the JDK
  `HttpClient` / Spring `RestClient` (thin client, no heavy bot framework; we use ~6 methods:
  `getUpdates`, `setWebhook`, `deleteWebhook`, `sendMessage`, `answerCallbackQuery`, `editMessageText`).

## 2. Configuration (env only)
| Variable | Purpose |
|---|---|
| `TELEGRAM_ENABLED` | feature flag |
| `TELEGRAM_BOT_TOKEN` | from @BotFather; never logged (masked in config dump) |
| `TELEGRAM_BOT_USERNAME` | for deep links |
| `TELEGRAM_MODE` | `polling` (local) or `webhook` (deployed) |
| `TELEGRAM_WEBHOOK_SECRET` | random ≥ 32 chars, sent via `setWebhook(secret_token)`; checked on every request |
| `APP_PUBLIC_BASE_URL` | for lesson links and webhook URL |

## 3. Inbound
- **Webhook**: `POST /api/v1/telegram/webhook/{pathSecret}`; reject unless header
  `X-Telegram-Bot-Api-Secret-Token` matches (constant-time compare); body size limit; respond 200 quickly,
  process async; dedupe by `update_id` (`telegram_updates` PK).
- **Polling**: single-threaded loop with `getUpdates(offset, timeout=30)`, offset persisted.
- Rate limiting per chat id (e.g., 20 commands/min, 10 mentor questions/hour).
- Messages from unlinked chats get only `/start` and `/help`.

## 4. Account linking
1. Logged-in web user → `POST /telegram/link-tokens` → 32-byte random token (base64url), store **SHA-256 hash**,
   `expires_at = now + 10 min`, single use, max 3 active per user.
2. Deep link `https://t.me/<bot>?start=<token>`.
3. Bot receives `/start <token>` → hash → lookup unused & unexpired → in one transaction: mark used, create
   `telegram_accounts(user_id, chat_id, tg_user_id)`; unique constraints prevent one chat linking two users.
4. Only private chats (`chat.type == private`) can link. Audit event written. Bot replies with confirmation;
   web polls status.
5. Unlink from web or `/settings` → status `UNLINKED`, chat id removed.
Threats covered: token guessing (256-bit), replay (single use), stale links (expiry), leaked link (10 min window,
bound to issuing user, visible in web "linked to @username — not you? unlink").

## 5. Lesson links
Link = `APP_PUBLIC_BASE_URL/lessons/<publicId>?src=tg`. Authentication stays the web session: if not logged
in, login then redirect back (redirect target validated to same-origin path). **No auth tokens inside Telegram
messages** (chat history is not a secure channel). Optional later: short-lived one-tap login links (5 min,
single use) — off by default.

## 6. Outbound notifications
Pipeline (channel-agnostic `notification` module):
```
scheduler tick (1/min) → compute due types per user in user's local time
 → INSERT notification_intents (dedupe_key = userId:type:localDate) ON CONFLICT DO NOTHING
 → worker: SELECT … WHERE status='PENDING' AND next_attempt_at<=now FOR UPDATE SKIP LOCKED LIMIT 20
 → set SENDING + lease → channel.send() → outcome → update + delivery_attempts row
```
Rules:
- **Daily lesson (default 08:00 local)**: payload built at send time (today's session might have changed).
- **Completion reminder (default 20:00 local)**: condition re-checked at send time; if completed → `CANCELLED`.
- **Quiet hours**: if due inside quiet hours → postponed to quiet end, unless that passes `expires_at` → `EXPIRED`.
- **Outcome mapping**: 2xx → SENT; 429 → retry after `retry_after`; 5xx/connect error → retry, exponential
  backoff with jitter (1, 2, 4, 8 min…) until `expires_at` (daily: +3 h); 400/403 (bot blocked, chat not
  found) → FAILED permanent, account marked `BLOCKED`; read timeout after request sent → **UNKNOWN, no
  retry** (avoid duplicate); lease expired after crash → UNKNOWN.
- Global send rate limit well under Telegram's documented limits.
- Weekly report (Sunday 19:00 local default), review-due, radar Must-Read (max 1/day), project milestones:
  same pipeline, each with its own preference toggle.

Example (Persian, as in spec):
```
سلام! وقت یادگیری امروز رسیده.
Day 42 — Database Indexing
موضوعات امروز:
• B-Tree Internals
• Composite Index
• Query Execution Plan
زمان مورد نیاز: ۶۰ دقیقه
[شروع درس ←]  (inline URL button)
```
Text sent with `parse_mode=HTML` and all dynamic values HTML-escaped.

## 7. Commands
| Command | MVP | Behaviour |
|---|---|---|
| `/start [token]` | ✓ | link or welcome |
| `/today` | ✓ | today's session, status, button to open |
| `/progress` | ✓ | streak, week completion, 11 levels (compact) |
| `/settings` | ✓ | inline keyboard: times, quiet hours, toggles; timezone change → link to web |
| `/help` | ✓ | list |
| `/mentor <q>` | ✓ | queues the question in the shared mentor thread (`channel_origin=TELEGRAM`); the answer arrives as a Telegram message once a Claude Code session processes the inbox (ADR-0009); ≤ ~3,500 chars, else summary + "continue on web" link |
| `/review` | M8 | due flashcards, inline buttons Again/Hard/Good/Easy |
| `/quiz` | v1 | 3 MCQs from due topics |
| `/roadmap` | v1 | current month/week outline + link |
| `/news` | v1 | top Radar items |
Complex content (diagrams, code exercises, labs) → "open in web" button.

## 8. Testing
- Unit: outcome mapping, quiet-hours math incl. DST and Asia/Tehran (UTC+3:30, no DST since 2022) vs America/New_York.
- Integration: WireMock stub of Telegram API (429 with `retry_after`, 500, timeout, 403) + Testcontainers DB; duplicate-tick test; restart-mid-send test.
- Contract: recorded sample updates (message, callback_query) from Telegram docs.
- Manual E2E with a real test bot in polling mode — recorded in VERIFICATION_LOG.
