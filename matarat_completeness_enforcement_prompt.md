# Matarat — Completeness & Anti-Shortcut Enforcement Prompt

**Use this together with `matarat_implementation_prompt.md`.** Paste it in the same session, either right after the original brief, or — if you're picking up work that already produced `MATARAT_ERP_BRIEF.md` — paste it as a follow-up and point the AI at both files.

---

## Why this exists

A prior pass over this spec produced a "brief" instead of an implementation, and in the process silently dropped requirements — not stylistic simplifications, but load-bearing pieces:

- The entire `work_schedules` table — without it, the overtime formula (`min(actual_hours, scheduled_shift_hours)`) has no data to run against.
- The entire `notifications` table, despite the Home screen requiring a notifications banner.
- The entire Business Logic section (cost formula, fraud-detection layering, historical-cost immutability, leave-balance-on-approval rule).
- The entire Security Checklist (bcrypt, token storage, rate limiting, TLS, parameterized queries).
- The Screens section entirely, despite this being a mobile app.
- The QA matrix, cut from 12 scenarios to 6, with no note of what was removed or why.

None of this was announced as a cut. It just wasn't there anymore. That's the failure mode this prompt exists to prevent.

---

## The rule

Implement — as real, working code (SQL migration files, backend route handlers with actual logic, Android Compose screens wired to the API) — **every single item in the master checklist below.** A markdown summary, a re-documentation, or an "architecture brief" is not a substitute for implementation and must never be presented as if it were the deliverable.

If you genuinely cannot finish something (complexity, ambiguity, time), that is allowed — but it must be named explicitly in a visible **Deferred** list with a one-line reason. It must never simply be absent, and it must never disappear quietly between one of your own turns and the next.

**If you're picking up after `MATARAT_ERP_BRIEF.md`:** treat every unchecked item below as a gap to close before doing anything else. That file is not evidence that those parts exist — nothing here is complete until it's in code.

---

## Master checklist

### Database tables (9 — all required)
- [ ] `employees`
- [ ] `attendance_logs`
- [ ] `breaks`
- [ ] `leave_requests`
- [ ] `geofence_zones`
- [ ] `fraud_logs`
- [ ] `work_schedules` — **dropped last time; do not drop again**
- [ ] `notifications` — **dropped last time; do not drop again**
- [ ] `audit_log`

### Business logic (implemented in backend code, not just described)
- [ ] §6.1 — Labor cost formula: regular/overtime split, computed server-side, historically immutable
- [ ] §6.2 — Overtime & differential multiplier logic
- [ ] §6.3 — Layered fraud detection: client pre-check *and* server authoritative recheck (haversine distance, impossible-travel, device-fingerprint), with hard-block vs. flag-for-review response paths
- [ ] §6.4 — Leave balance deducted on approval (not submission); over-balance requests blocked

### Security checklist (9 — all required)
- [ ] Passwords hashed with bcrypt/Argon2; never logged or stored in plaintext
- [ ] Short-lived JWT access token + refresh-token rotation
- [ ] Tokens stored in Android Keystore-backed encrypted storage
- [ ] Every role/permission check enforced server-side, on every endpoint
- [ ] Cost, approval, and fraud verdicts computed server-side only
- [ ] Rate limiting on login and check-in endpoints
- [ ] TLS-only API traffic
- [ ] Parameterized queries throughout
- [ ] Audit log entries written for sensitive admin actions

### Screens (7 — real UI, not stubs)
- [ ] Login (no role switcher in production build)
- [ ] Home (check-in/out, live cost, notifications banner)
- [ ] Leave Requests (incl. PERMISSION type, balance shown pre-submit)
- [ ] History (filterable, exportable)
- [ ] Manager Approval (incl. Team Attendance Overview tab)
- [ ] Admin Control (incl. Analytics Dashboard + report export)
- [ ] Profile

### API endpoints (all from §8)
- [ ] `POST /auth/login`, `POST /auth/refresh`
- [ ] `POST /attendance/check-in`, `POST /attendance/check-out`, `GET /attendance/history`
- [ ] `POST /leave-requests`, `GET /leave-requests`, `PATCH /leave-requests/:id/approve`, `PATCH /leave-requests/:id/reject`
- [ ] `GET/POST/PATCH /admin/employees`
- [ ] `GET/POST/PATCH/DELETE /admin/geofences`
- [ ] `GET /admin/fraud-logs`
- [ ] `GET /admin/reports/payroll`

### Tests (12 — all required, as actual test code)
- [ ] 1. Check-out with no prior check-in
- [ ] 2. Duplicate check-in same day
- [ ] 3. Mock-location check-in → blocked + logged
- [ ] 4. Outside geofence → blocked + logged
- [ ] 5. Physically impossible travel between two check-ins → flagged
- [ ] 6. Leave rejected with reason → reason visible to employee
- [ ] 7. Leave exceeding balance → blocked
- [ ] 8. Employee calls admin-only endpoint → 403
- [ ] 9. Rate change → future logs use new rate, past logs unchanged
- [ ] 10. App killed mid check-in → no corrupt record on retry
- [ ] 11. Offline check-in → queues → syncs → cost matches
- [ ] 12. Manager approves from their device → visible on employee's device

---

## Self-verification gate — required before you say "done"

Before declaring anything complete, produce a traceability table:

| Requirement | File / endpoint / function | Status |
|---|---|---|

Every row must be **Done** or **Deferred (reason)**. Every item in the master checklist above must appear as a row — if one doesn't, that's a bug in your own output; go back and add it before finishing, don't just note the gap and move on.

---

## Explicit anti-patterns — do not do these

- Do not answer an implementation request with a brief, summary, or documentation file as if it were the deliverable.
- Do not drop a table, field, business rule, or test because it seemed minor — nothing on this checklist is minor; the overtime calculation literally cannot run without `work_schedules`.
- Do not condense the 12-item test list without saying, explicitly, which items you removed and why.
- Do not let context-window pressure across a long session cause later work to "forget" requirements from earlier in the brief. Re-read the master checklist above at the start of every work session, and maintain an `IMPLEMENTATION_CHECKLIST.md` file inside the repo itself that you update as you go — don't rely on conversation memory to track what's done.
