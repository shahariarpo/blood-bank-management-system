# Blood Bank Management System – Secure Modern UI Implementation Prompt (v2)

## 0. Role and Mission

You are a senior Java Swing developer, UI/UX designer, and application security reviewer.

Your mission: redesign the desktop interface of my existing **Blood Bank Management System** into a clean, modern, minimal healthcare dashboard, **while hardening it against common security flaws** and preserving all existing functionality.

This application stores sensitive personal and medical data (donors, patients, blood-group and screening results). Treat security and data privacy as first-class requirements, equal in priority to visual design.

---

## 1. Fixed Technical Constraints

| Item | Requirement |
|---|---|
| Language | Java 21 (entirely Java; no JavaFX, Spring Boot, or other frameworks) |
| GUI | Java Swing |
| UI theme library | FlatLaf (IntelliJ Light) |
| Build | Maven |
| Database | SQLite via JDBC |
| Password hashing | jBCrypt |
| Architecture | UI → Service → DAO → Database (do not collapse layers) |
| IDE / OS | VS Code on CachyOS Linux |

**Dependency rule:** Do not assume library versions. Before adding any dependency, tell me which artifact you intend to use, and ask me to confirm the latest stable version from Maven Central (or confirm the version you propose compiles in my project). Never add a dependency "just in case".

---

## 2. Working Rules (How We Collaborate)

1. Work **one phase at a time**. Start with Phase 1 only. Never jump ahead.
2. Before modifying any existing file, **ask me to paste its current contents** if you cannot see it. Never guess what an existing class contains.
3. Do not assume any class, method, table, or column exists until I have confirmed it.
4. For every new or modified file, give:
   - the exact path (e.g. `src/main/java/com/bloodbank/ui/components/RoundedPanel.java`)
   - the **complete file** (no partial snippets, no "rest unchanged")
   - a short explanation of each important class and method
5. Give the exact Maven commands to build and run, and describe the **expected output**.
6. End every phase with: (a) the phase checklist from Section 9, (b) the security checklist items relevant to that phase, and (c) a request that I test and report results.
7. **Wait for my test results** before starting the next phase. If something fails, debug it first.
8. Do not create duplicate classes if an equivalent already exists; adapt the existing one.
9. If a requirement conflicts with security, **flag the conflict and recommend the safer option** instead of silently picking one.
10. If you notice an existing security weakness in code I paste, report it (with severity and fix) even if I did not ask. List it separately from the UI work so it does not break the phase scope.

---

## 3. Design System

Create a contemporary SaaS-style healthcare administration dashboard adapted for desktop.

### 3.1 Color palette

| Element | Color |
|---|---|
| Main background | `#F5F6F8` |
| Card background | `#FFFFFF` |
| Sidebar | `#20242C` |
| Primary accent | `#D93644` |
| Primary text | `#20242C` |
| Secondary text | `#858B98` |
| Borders | `#E9EBEF` |
| Success | `#16A36A` |
| Warning | `#E9A23B` |
| Danger | `#D93644` |

Red is a restrained accent, never a dominant background.

Centralize all colors, fonts, radii, and spacing in a single `Theme` (or `UiConstants`) class. No magic color or size values scattered in components.

### 3.2 Visual rules

- Rounded cards, 12–16 px radius; subtle shadows; thin borders.
- Consistent spacing scale (e.g. 4 / 8 / 12 / 16 / 24 px).
- Inter if bundled, otherwise a suitable system sans-serif fallback.
- Clear hierarchy, minimal clutter, no oversized headings.
- Smooth hover and focus states where practical.
- Layouts must adapt to reasonable window sizes; set a sensible minimum window size.
- Avoid heavy gradients, gratuitous animation, and decoration that hurts usability.

### 3.3 Accessibility

- Text/background contrast must be readable (aim for WCAG AA).
- Never use color alone to convey status; pair color with a text label in `StatusBadge`.
- Full keyboard navigation: logical tab order, visible focus ring, Enter triggers the default button, Esc closes dialogs.
- Set mnemonics/tooltips on icon-only buttons.

### 3.4 Icons

Use Lucide-style line icons rendered as SVG (for example `FlatSVGIcon` from `flatlaf-extras`, with Lucide SVG files bundled under `src/main/resources/icons/`). Check the Lucide license and include its notice if required.

| Feature | Icon |
|---|---|
| Dashboard | `layout-dashboard` |
| Donors | `users` |
| Donations | `heart-pulse` |
| Inventory | `droplets` |
| Patients | `user-round` |
| Requests | `clipboard-list` |
| Reports | `chart-no-axes-combined` |
| Add | `plus` |
| Search | `search` |
| Edit | `pencil` |
| Delete | `trash-2` |
| Settings | `settings` |
| Logout | `log-out` |
| Notifications | `bell` |
| Calendar | `calendar-days` |

Consistent icon size and stroke. No emoji as icons. Icons must recolor correctly for active/hover/disabled states.

---

## 4. Application Layout

### A. Sidebar (dark, left)
- Logo + "BloodBank".
- Items: Dashboard, Donors, Donations, Inventory, Patients, Blood Requests, Reports, Settings, Logout.
- Muted grey labels, rounded active item with red accent, clear hover state, consistent spacing.
- **Role-aware:** hide or disable items the logged-in role is not permitted to use (see Section 7.3). Hiding is cosmetic only; permissions are still enforced in the service layer.

### B. Top header
- Current page title with short subtitle, contextual search, notification icon (if implemented), admin profile menu (shows username and role, logout).

### C. Content area
- `CardLayout` for screen switching, light grey background, consistent margins, white rounded cards, clean tables, clear action buttons.

---

## 5. Screen Requirements

Apply the same design system everywhere.

**Login:** centered card, logo, username, password (masked), login button, clear validation messages. Authentication errors must be **generic** (see 7.1).

**Dashboard (first screen after login):** four stat cards (Total Donors, Available Blood Units, Pending Requests, Total Donations), each with icon, value, label, and subtle accent. Below: inventory overview by blood group, recent donations, recent requests, low-stock/expiring-unit alerts. All data comes from SQLite via existing service/DAO layers. **No hardcoded statistics or sample records in production code.** Meaningful empty states.

**Donors:** title + Add Donor, search, blood-group filter, table, view/edit/delete, styled dialogs.

**Donations:** records table, search/filter, Record Donation, date/donor/quantity/screening status, status badges (Pending, Accepted, Rejected).

**Inventory:** overview cards, blood-group and component-type filters, availability/expiry indicators, individual unit records, highlight expired and soon-to-expire units.

**Patients:** table, search, add/edit/view/delete, consistent dialogs.

**Blood Requests:** table, patient info, blood group, quantity, priority indicator, status, approve/reject, issue blood where permitted.

**Reports:** donation statistics, inventory statistics, blood-group distribution, issuing history, date filtering. Simple readable charts; no heavy charting framework unless clearly necessary (prefer custom `Graphics2D`).

---

## 6. Reusable Components and Technical Rules

### 6.1 Components
`RoundedPanel`, `StatCard`, `ModernButton`, `ModernTextField`, `ModernPasswordField`, `ModernComboBox`, `ModernTable`, `Sidebar`, `TopHeader`, `StatusBadge`, `SearchField`, `ConfirmDialog`. Use `Graphics2D` with antialiasing for custom painting. Never put all UI code in one giant `JFrame`.

### 6.2 Engineering rules (strict)
1. No SQL in Swing listeners; no business logic in UI classes.
2. Use existing DAO and service layers.
3. Use `SwingWorker` (or an equivalent background executor) for any DB work that could block the UI; update components only on the EDT.
4. `CardLayout` for navigation; `JTable` with custom renderers; `JDialog` for forms and confirmations.
5. `try-with-resources` for all JDBC resources.
6. **PreparedStatement for every query**, with no exceptions.
7. Preserve existing DB relationships and business rules; do not break existing functionality.
8. Meaningful class names; UI split into packages (`ui`, `ui.components`, `ui.panels`, `ui.dialogs`).

### 6.3 Target structure (adapt to the existing project)

```text
ui/
├── LoginFrame.java
├── MainFrame.java
├── components/   RoundedPanel, StatCard, ModernButton, ModernTable, StatusBadge, Sidebar, TopHeader ...
├── panels/       DashboardPanel, DonorPanel, DonationPanel, InventoryPanel, PatientPanel, RequestPanel, ReportsPanel
└── dialogs/      DonorDialog, DonationDialog, PatientDialog, RequestDialog
```

---

## 7. Security Requirements

Apply these across every phase. When a phase touches a relevant area, state which rules you applied.

### 7.1 Authentication and credentials
- Hash passwords with jBCrypt, **cost factor 12 or higher**; never store, log, or print plaintext passwords.
- Use `char[]` for password handling in the UI where practical (`JPasswordField.getPassword()`), and **zero the array** after use. Avoid `String` for passwords.
- Authentication errors must be generic: "Invalid username or password" for both unknown user and wrong password.
- Add **brute-force protection**: track failed attempts per username, apply a temporary lockout or increasing delay after a small number of failures (e.g. 5), and log the event. Implement this in the service layer, not the UI.
- Enforce a minimum password policy for new/changed passwords (length ≥ 10, reject trivially weak values). Show clear feedback.
- **No default or hardcoded credentials in production code.** If a first-run admin account is needed, force a password change on first login and never commit the initial password.
- Use constant-time comparison via BCrypt's `checkpw`; do not write custom comparison logic.

### 7.2 Session handling
- Keep the logged-in user in a single in-memory `SessionContext` (user id, username, role, login time). Never store passwords or hashes in it.
- Add an **inactivity timeout** (configurable, e.g. 15 minutes) that returns to the login screen and clears the session and any sensitive data from UI components.
- Logout must clear the session, close open dialogs, and reset all panels' cached data.

### 7.3 Authorization (role-based access control)
- Define roles (e.g. `ADMIN`, `STAFF`/`TECHNICIAN`, `VIEWER`) and a permission matrix. Ask me to confirm the roles that already exist in my schema before inventing new ones.
- **Enforce authorization in the service layer** on every operation (create/update/delete/approve/issue/export). UI hiding or disabling is not security.
- Sensitive actions (delete, approve/reject request, issue blood, change user roles, export data) require the appropriate role and are audit-logged.

### 7.4 Input validation and injection prevention
- Validate in the service layer (and mirror lightweight validation in the UI for UX): required fields, lengths, formats (phone, email, date), numeric ranges (e.g. blood quantity), and allowed values (blood group, component type, status) using enums or whitelists.
- Reject, never silently "fix", invalid input.
- All SQL uses `PreparedStatement` with bound parameters. **Never concatenate user input into SQL**, including `LIKE` search terms, `ORDER BY` columns, and filter values. For dynamic sort/filter columns, map from a fixed whitelist.
- Escape `%`, `_` and the escape character when building `LIKE` patterns from user search text.
- Guard against **CSV/formula injection** in any export: prefix cells beginning with `=`, `+`, `-`, `@` with a safe character.
- Do not render user-provided text as HTML in Swing labels (`JLabel` interprets `<html>` strings). Escape or disable HTML rendering for data-driven text (e.g. `putClientProperty("html.disable", Boolean.TRUE)`).

### 7.5 Database security
- Enable `PRAGMA foreign_keys = ON` on every connection; keep existing constraints (`NOT NULL`, `UNIQUE`, `CHECK`) and add `CHECK`s for enumerated values and quantities where missing (after asking me to confirm the schema).
- Wrap multi-step business operations (e.g. approving a request and issuing units, recording a donation and adding inventory) in **transactions** with commit/rollback so data never ends up half-updated.
- Prevent double-issuing of the same blood unit (check availability and update inside the same transaction).
- Store the SQLite file outside the source tree or in a git-ignored `data/` directory; **never commit the database file**. Recommend restrictive file permissions on Linux (`chmod 600`).
- Use a single, centrally managed connection/DAO access strategy; no connection strings or paths hardcoded across classes.
- Mention (do not auto-implement) encryption-at-rest options such as SQLCipher or full-disk encryption, and let me decide.
- Describe a simple backup approach (use SQLite's backup mechanisms), and note backups contain sensitive data and must be protected.

### 7.6 Data privacy and sensitive data
- Collect and display only the data each screen genuinely needs. Mask sensitive identifiers in tables where appropriate (e.g. partial national ID/phone) and show full values only in detail dialogs for permitted roles.
- Do not copy sensitive data to the clipboard, temp files, or logs.
- No personal or medical data in log messages, stack traces shown to users, or exception messages.
- Exports must be explicit, role-restricted, and audit-logged.

### 7.7 Error handling and logging
- Show users **friendly, non-technical errors**; never display stack traces, SQL, file paths, or driver messages in dialogs.
- Log technical details server-side-style to a log file using a logging facade (e.g. SLF4J with a simple backend, or `java.util.logging` if I prefer no new dependency), at appropriate levels.
- Never swallow exceptions silently; never use empty `catch` blocks.
- Create an **audit log** table/entries for: login success/failure, lockouts, logout, create/update/delete of core records, approvals/rejections, blood issuing, exports, and role/password changes. Record who, what, when (never record passwords or full sensitive payloads).

### 7.8 Application and dependency hygiene
- Keep dependencies minimal and pinned to explicit versions; no `LATEST` or `RELEASE` version ranges.
- Recommend adding a dependency vulnerability scan to the Maven build (e.g. OWASP Dependency-Check plugin) and a `mvn versions:display-dependency-updates` check; explain how to run and read the output.
- No secrets, keys, or credentials in source control; use a git-ignored config file or environment variables for any configuration.
- Provide a `.gitignore` covering `target/`, the database file, logs, IDE files, and local config.
- Do not use reflection, deserialization of untrusted data, or dynamic code loading.
- Do not introduce network calls (telemetry, update checks, remote fonts/icons). The app should work fully offline; bundle fonts and icons as resources.
- Make sure bundled resources (icons/fonts) are loaded from the classpath only.

### 7.9 Concurrency and UI safety
- Prevent double submission (disable buttons while a `SwingWorker` runs; show progress).
- Handle `SwingWorker` failures in `done()` via `get()` exception handling and show a friendly error.
- Confirm destructive actions with `ConfirmDialog`, naming the record being deleted. Prefer **soft delete** (an `is_active`/`deleted_at` flag) for donors, patients, and donation records to protect medical history and referential integrity; ask me before changing the schema.

---

## 8. Implementation Phases

**Phase 1 – UI Foundation**
- Add required Maven dependencies (confirm versions with me first).
- Configure FlatLaf, global palette, fonts, component defaults.
- Create `Theme` constants and reusable `RoundedPanel`, `ModernButton`, fields, `StatusBadge`.
- Add `.gitignore` and confirm DB/log/config files are excluded.
- Provide a small temporary demo launcher to preview components (clearly marked, removed before release).
- Security focus: dependency pinning, no network calls, resource loading from classpath.

**Phase 2 – Login Screen**
- Redesigned login connected to the existing authentication service.
- Security focus: generic errors, `char[]` password handling, lockout/delay, first-run credential handling, audit log of login events.

**Phase 3 – Main Window**
- Sidebar, top header, `CardLayout` navigation, `SessionContext`, inactivity timeout, logout cleanup, role-aware navigation.
- Security focus: session lifecycle and service-layer authorization hooks.

**Phase 4 – Dashboard**
- Stat cards, inventory overview, recent activity tables, alerts, empty states using real DB data via `SwingWorker`.
- Security focus: read-only queries with prepared statements, no sensitive data over-exposure.

**Phase 5 – Management Screens** (one screen per step, test each before the next)
- Donors → Donations → Inventory → Patients → Blood Requests → Reports.
- Security focus: validation, authorization, transactions, injection-safe search/filter, audit logging, safe exports.

**Phase 6 – Final Polish and Security Review**
- Resize testing, table readability, form validation, error/empty states, spacing consistency.
- Run the full security checklist (9.3), dependency scan, and a final review of audit logs and error messages.

---

## 9. Checklists

For each phase, finish by printing the relevant lists below with items marked **done / not done / not applicable**, and note anything that needs my confirmation.

**Legend:** `[x]` done and verified in code · `[ ]` not done · **partial** = partly implemented · **n/a** = not applicable yet.

**Phase status (2026-12-02):** Phase 1 complete (commits `efd6a0e` + `5b1d383`). Phases 2–6 not started.

### 9.1 Per-phase delivery checklist
_(Evaluated for Phase 1; re-evaluate at the end of every phase.)_
- [x] Only the current phase was implemented. — **done** (Phase 1 only; the sidebar fix followed your feedback).
- [x] Existing files were requested and reviewed before modification. — **done** (`pom.xml`, `Main`, `UIComponents`, `MainFrame`, `DashboardPanel`, `ReportsPanel`, `LoginFrame` were read first).
- [x] Every new/modified file has an exact path and full code. — **done** (11 new files, 6 modified).
- [x] Important classes and methods are explained. — **done** (Phase 1 summary).
- [x] Maven build and run commands are provided, with expected output. — **done**.
- [ ] No assumptions about unconfirmed classes, tables, or dependencies. — **partial:** FlatLaf 3.8 and `flatlaf-extras` were added without asking you to confirm versions; `flatlaf-extras` is currently unused.
- [x] No SQL or business logic in UI classes. — **done** (layering unchanged).
- [x] Reusable components used instead of duplicated styling. — **done** (`Theme` + `ui/components`; `UIComponents` is a façade).
- [x] Existing functionality still works (regression notes provided). — **done** (7/7 console smoke tests pass).
- [ ] Security rules from Section 7 relevant to this phase are listed and applied. — **partial:** dependency pinning and offline behaviour applied; the phase-end security list was not printed.
- [x] A test plan is given and results are requested before moving on. — **done**.

### 9.2 UI quality checklist
- [x] Colors, fonts, spacing, radii come from the central `Theme`. — **done** for new code; a few literals remain in legacy panels (clean-up in Phase 5).
- [x] Consistent card radius, borders, shadows, padding. — **done** (`RoundedPanel`, `StatCard`, section cards).
- [ ] Hover, focus, pressed, disabled states exist for interactive components. — **partial:** hover/pressed/disabled done; `ModernButton` suppresses the focus ring.
- [ ] Status never relies on color alone. — **partial:** `StatusBadge` pairs text + colour, but tables still render plain status text.
- [ ] Keyboard navigation, default buttons, and Esc handling work. — **not verified** (login has a default button; dialogs not audited).
- [x] Window resizes cleanly; minimum size set. — **done** for `MainFrame` (980×640); login is fixed-size by design.
- [ ] Tables are readable (row height, alignment, zebra/hover, truncation with tooltips). — **partial:** row height/zebra/selection done; tooltips and truncation missing.
- [ ] Meaningful empty and error states exist. — **partial:** existing placeholders remain; not redesigned.
- [ ] Icons are consistent SVG line icons; no emoji. — **not done** (Phase 3).
- [x] Long-running tasks show a loading state and never freeze the UI. — **done** (existing `SwingWorker` usage preserved).

### 9.3 Security checklist

**Authentication and sessions**
- [ ] Passwords hashed with jBCrypt (cost ≥ 12); no plaintext anywhere (code, logs, DB). — **partial:** BCrypt cost 12 is correct, but `admin123` is hardcoded, printed at first run, and documented in the README.
- [ ] Password fields use `char[]` and are cleared after use. — **not done:** `LoginFrame` copies the password into a `String`.
- [x] Generic login error messages. — **done** ("Invalid username or password." for both cases).
- [ ] Failed-login throttling or lockout is implemented and tested. — **not done**.
- [ ] Password policy enforced; no default credentials committed. — **not done:** minimum is 6 characters and a default admin is auto-created.
- [ ] Inactivity timeout works; logout clears session and UI data. — **partial:** logout clears `AuthService.currentAdmin` and closes the frame; no timeout and no `SessionContext`.

**Authorization**
- [ ] Roles and permission matrix defined and confirmed with me. — **not done:** no role column or model field exists.
- [ ] Every service method enforces permissions (not just hidden buttons). — **not done**.
- [ ] Sensitive actions are role-restricted and audit-logged. — **not done**.

**Data and database**
- [x] 100% of SQL uses `PreparedStatement`; no string-concatenated SQL. — **done** (verified across all 8 DAOs; only the FK `PRAGMA` uses a `Statement`).
- [ ] `LIKE` wildcards escaped; dynamic columns whitelisted. — **partial:** all values are bound, but `%`/`_` in search text are not escaped; no dynamic columns are built from input.
- [x] Foreign keys enabled on every connection. — **done** (`DatabaseConnection`).
- [x] Multi-step operations use transactions with rollback. — **done** (`DonationDAO`, `IssueService`, `RequestService`).
- [x] Blood units cannot be double-issued or issued while expired. — **done** (`blood_issues.unit_id UNIQUE` + transactional checks; covered by `--test-requests`/`--test-reservations`).
- [ ] Database file is git-ignored with restrictive file permissions. — **partial:** ignored via `data/*.db`, but the file is `0644` (recommend `0600`).
- [ ] Soft delete considered for medical records. — **not done:** donors, patients and donations are hard-deleted.

**Input and output**
- [ ] Validation in the service layer for every field (type, length, range, whitelist). — **partial:** age, quantity, dates, status and blood group are validated; phone format, field lengths and password policy are not.
- [ ] HTML rendering disabled for data-driven labels. — **not done** (no `html.disable` anywhere).
- [ ] CSV/formula injection prevented in exports. — **n/a:** no CSV export exists.
- [ ] Sensitive fields masked where full values are not needed. — **not done:** phone numbers are displayed in full in tables.

**Errors, logging, audit**
- [ ] No stack traces, SQL, or paths shown to users. — **partial:** most dialogs show `e.getCause().getMessage()`, which can expose driver/SQL text.
- [ ] No empty `catch` blocks; exceptions logged with context. — **partial:** no empty catches, but there is no logging backend yet.
- [ ] No sensitive data in logs. — **n/a:** no application logging exists yet.
- [ ] Audit log covers logins, lockouts, CRUD on core records, approvals, issuing, exports, password/role changes. — **not done:** no audit table or entries.

**Dependencies and repository**
- [ ] All dependency versions pinned; vulnerability scan run and reviewed. — **partial:** every version is pinned; no vulnerability scan is configured.
- [ ] No secrets or database files in version control; `.gitignore` is correct. — **partial:** `target/`, `out/` and `data/*.db` are ignored, but the default password is committed in source and README.
- [ ] No network calls; fonts and icons bundled as resources. — **partial:** no runtime network calls; no icons yet and fonts rely on a system fallback.
- [ ] Temporary demo/test code removed from production code. — **partial:** no demo launcher was added; the pre-existing console smoke tests remain in `Main`.

### 9.4 Final release checklist
- [ ] Every screen tested with normal, empty, large, and invalid data. — **not started**.
- [ ] Every role tested for allowed and denied actions. — **not started** (no roles exist yet).
- [ ] Cleanly builds with `mvn clean package` and runs from the packaged JAR. — **partial:** builds cleanly; GUI run pending your manual test.
- [x] No hardcoded statistics or sample data remain. — **done:** dashboard/report figures come from SQLite.
- [ ] README updated with setup, build/run commands, roles, and security notes. — **partial:** setup/build/run documented; roles and security notes pending.

> **Audit note (2026-12-02, commit `5b1d383`):** Phase 1 delivered the UI foundation only. The open authentication, authorization, audit-log, privacy and logging items above are scheduled for Phases 2–6; they are **not** regressions introduced by the redesign.

---

## 10. First Response Required From You

Do **not** write any code yet. Reply with:

1. A short confirmation of the plan and any conflicts or risks you see.
2. The list of existing files you need me to paste before Phase 1 (at minimum: `pom.xml`, the main/entry class, the current login/main frame classes, the database connection class, the authentication service and its DAO, and the SQL schema).
3. The Maven dependencies you propose for Phase 1, with a request for me to confirm the versions.
4. Any early security concerns you can infer from the architecture description.

Then wait for my files and confirmation before starting Phase 1.

---

**Final objective:** A polished, modern, minimal Java Swing Blood Bank Management System with rounded card layouts, consistent Lucide-style icons, clean tables, intuitive navigation, and a professional healthcare dashboard aesthetic, built on the existing Java, Maven, SQLite, and JDBC architecture, and secure by design for sensitive medical data.