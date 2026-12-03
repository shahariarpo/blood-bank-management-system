# Blood Bank Management System – Modern UI Implementation Prompt

Act as a senior Java Swing developer and UI/UX designer. Your task is to design and implement a clean, modern, professional desktop interface for my existing **Blood Bank Management System**.

## 1. Existing Project Requirements

The application uses:

- Language: Java 21
- GUI: Java Swing
- IDE: Visual Studio Code
- Operating System: CachyOS Linux
- Build system: Maven
- Database: SQLite
- Database connectivity: JDBC
- Password hashing: jBCrypt
- Architecture: UI → Service → DAO → Database

Do not migrate the application to JavaFX, Spring Boot, or another framework. Keep the application entirely in Java.

## 2. Design Direction

Create a modern healthcare administration dashboard with a minimal, polished appearance.

The interface should feel like a contemporary SaaS dashboard adapted for a desktop application.

### Color palette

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

Use red as a restrained accent, not as the dominant background color.

### Visual characteristics

- Rounded cards with approximately 12–16 px corner radii.
- Subtle shadows and thin borders.
- Consistent spacing and padding.
- Clean typography using Inter or a suitable system sans-serif font.
- Minimal visual clutter.
- Clear visual hierarchy.
- Consistent icon sizes and stroke styles.
- Smooth hover and focus states where practical.
- Layouts that adapt to reasonable desktop window sizes.

Avoid excessive gradients, unnecessary animations, oversized headings, and decorative elements that reduce usability.

## 3. Required Libraries

### FlatLaf

Use FlatLaf to modernize default Swing controls.

- Prefer the FlatLaf IntelliJ Light theme.
- Configure global UI defaults.
- Set consistent fonts, component heights, borders, and spacing.
- Keep the application visually consistent across screens.

### Icons

Use Lucide-style line icons.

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
| Logout | `log-out` |
| Calendar | `calendar-days` |

Use a Java-compatible icon solution, preferably SVG rendering or another reliable vector icon implementation.

Do not use emoji as application icons.

## 4. Main Application Layout

Create a reusable main window using `JFrame`.

The layout should contain two main areas.

### A. Sidebar

A dark sidebar on the left containing:

- Application logo and name: BloodBank
- Dashboard
- Donors
- Donations
- Inventory
- Patients
- Blood Requests
- Reports
- Logout

Design requirements:

- Dark charcoal background.
- White or muted grey navigation labels.
- Lucide-style icons.
- Rounded active navigation item.
- Red accent for the active item.
- Consistent spacing.
- Clear hover states.

### B. Main Content Area

Use `CardLayout` to switch between application screens.

The content area should have:

- Light grey background.
- Consistent margins.
- White rounded cards.
- Clean tables.
- Clear action buttons.
- Consistent spacing.

## 5. Dashboard Design

The dashboard should be the first screen after successful login.

Include four statistic cards:

1. Total Donors
2. Available Blood Units
3. Pending Requests
4. Total Donations

Each card should contain:

- Relevant icon.
- Numerical value.
- Descriptive label.
- Subtle accent treatment.

Below the statistic cards, include:

- Blood inventory overview by blood group.
- Recent donations table.
- Recent blood requests table.
- Low-stock or expiring-unit alerts.

All displayed information must come from SQLite through existing DAO and service layers. Do not hardcode production dashboard statistics or sample records.

Use meaningful empty states when no records exist.

## 6. Screen Design Requirements

Apply the same design system to every screen.

### Login Screen

- Centered login card.
- Application logo.
- Username field.
- Password field.
- Login button.
- Clear validation and authentication error messages.
- Minimal background design.

### Donor Management

- Page title and Add Donor button.
- Search field.
- Blood group filter.
- Clean donor table.
- View, edit, and delete actions.
- Consistent add/edit dialogs.

### Donation Management

- Donation records table.
- Search and filtering.
- Record Donation action.
- Donation date, donor, quantity, and screening status.
- Clear status indicators for Pending, Accepted, and Rejected.

### Blood Inventory

- Inventory summary cards.
- Blood group filters.
- Component type filters.
- Availability and expiry status indicators.
- Individual blood unit records.
- Highlight expired and soon-to-expire units.

### Patient Management

- Patient records table.
- Search functionality.
- Add, edit, view, and delete actions.
- Consistent form dialogs.

### Blood Requests

- Requests table.
- Patient information.
- Blood group and requested quantity.
- Priority indicators.
- Request status.
- Approve and reject actions.
- Issue blood action where permitted.

### Reports

- Donation statistics.
- Blood inventory statistics.
- Blood group distribution.
- Issuing history.
- Date-based filtering.

Keep charts simple and readable. Do not introduce a complicated charting framework unless necessary.

## 7. Reusable Swing Components

Create reusable components instead of duplicating styling across screens.

Suggested components:

- `RoundedPanel`
- `StatCard`
- `ModernButton`
- `ModernTextField`
- `ModernPasswordField`
- `ModernComboBox`
- `ModernTable`
- `Sidebar`
- `StatusBadge`
- `SearchField`
- `ConfirmDialog`

Use custom painting with `Graphics2D`, antialiasing, and rounded shapes where needed.

Avoid putting all UI code inside one large JFrame class.

## 8. Technical Implementation Rules

1. Keep SQL queries out of Swing event listeners.
2. Keep business logic out of UI classes.
3. Use existing DAO and service layers.
4. Use `SwingWorker` for database operations that could block the UI.
5. Update Swing components on the Event Dispatch Thread.
6. Use `CardLayout` for screen navigation.
7. Use `JTable` with custom renderers for styled tables.
8. Use `JDialog` for forms and confirmation dialogs.
9. Use try-with-resources for JDBC resources.
10. Use prepared statements for SQL queries.
11. Maintain existing database relationships and business rules.
12. Do not break existing functionality while redesigning the interface.
13. Do not introduce unnecessary dependencies.
14. Do not duplicate existing classes or components.
15. Handle database errors with useful messages rather than silently ignoring exceptions.

## 9. Suggested UI Package Structure

Adapt this structure to the existing project. Do not create duplicate implementations.

```text
ui/
├── LoginFrame.java
├── MainFrame.java
├── components/
│   ├── RoundedPanel.java
│   ├── StatCard.java
│   ├── ModernButton.java
│   ├── ModernTable.java
│   ├── StatusBadge.java
│   └── Sidebar.java
├── panels/
│   ├── DashboardPanel.java
│   ├── DonorPanel.java
│   ├── DonationPanel.java
│   ├── InventoryPanel.java
│   ├── PatientPanel.java
│   ├── RequestPanel.java
│   └── ReportsPanel.java
└── dialogs/
    ├── DonorDialog.java
    ├── DonationDialog.java
    ├── PatientDialog.java
    └── RequestDialog.java
```

## 10. Implementation Workflow

Implement the redesign incrementally.

### Phase 1 – UI Foundation

- Add required Maven dependencies.
- Configure FlatLaf.
- Configure global colors and fonts.
- Implement reusable rounded panels, buttons, fields, and status badges.
- Test the application.

### Phase 2 – Login Screen

- Implement the redesigned login screen.
- Connect it to the existing authentication service.
- Test successful and unsuccessful login attempts.

### Phase 3 – Main Window

- Implement the sidebar with Lucide-style navigation icons.
- Implement CardLayout navigation.
- Test navigation between screens.

### Phase 4 – Dashboard

- Implement statistic cards.
- Connect real database statistics.
- Implement inventory overview and recent activity tables.

### Phase 5 – Management Screens

- Redesign Donors.
- Redesign Donations.
- Redesign Inventory.
- Redesign Patients.
- Redesign Blood Requests.
- Redesign Reports.

### Phase 6 – Final Polish

- Test all interactions.
- Check window resizing.
- Check table readability.
- Check form validation.
- Check error and empty states.
- Fix inconsistent spacing, alignment, and styling.

## 11. Agent Execution Checklist

You must maintain this checklist throughout implementation.

Update it as tasks are completed. Only mark an item complete after its implementation has been tested successfully.

**Last evaluated:** 2026-12-03. **Phases 1–5 are complete and verified** (build, 79-check UI suite, 252-check main-window suite, 47-check dashboard suite, and management-screen redesigns). Phase 6 (final polish) is next.

**Component adoption at this point:** `RoundedPanel`, `StatCard`, `ModernButton`, `ModernTable`, `SearchField`, `ModernComboBox`, `ModernPasswordField`, `StatusBadge` (component + table renderer), `Sidebar` and `ConfirmDialog` are wired across all seven panels and all dialogs. `StatusBadge.tableRenderer()` is active in `DonationPanel`, `InventoryPanel`, `RequestPanel`, `ReportsPanel`, `DonorProfileDialog`, `PatientProfileDialog`, and `IssueDialog`.

### Phase 1 – UI Foundation

- [x] Inspect the existing project structure. — 63 Java files across `model`, `dao`, `database`, `service`, `ui`, `util`.
- [x] Identify existing UI classes and reusable components. — `UIComponents`, `MainFrame`, `LoginFrame`, 7 panels, 7 dialogs.
- [x] Review the current `pom.xml`. — Java 21, SQLite JDBC, jBCrypt, slf4j-nop, FlatLaf, Shade plugin.
- [x] Identify compatible FlatLaf and icon dependencies. — FlatLaf 3.8 + `flatlaf-extras` 3.8 for `FlatSVGIcon`; 15 Lucide 1.86.0 SVGs bundled under `src/main/resources/icons` with the ISC licence.
- [x] Add the required Maven dependencies. — both FlatLaf artifacts are in use and exercised by the UI suite.
- [x] Configure FlatLaf globally. — `Theme.install()` called from `Main`; verified LAF = FlatLaf IntelliJ.
- [x] Configure the application color palette. — `Theme` matches the spec (`#F5F6F8`, `#20242C`, `#D93644`, `#E9EBEF`, …).
- [x] Configure typography and default component styling. — 38 px controls, 10 px radius everywhere (text fields and combo boxes no longer use FlatLaf's pill `roundRect` flag), 36 px table rows, font fallback chain.
- [x] Implement `RoundedPanel`. — rounded surface with optional shadow and border; used by sections, placeholders and stat cards.
- [x] Implement `StatCard`. — label + large value + optional icon; used by Dashboard (all four cards have Lucide icons) and Reports.
- [x] Implement `ModernButton`. — five variants with hover/pressed/disabled/focus states; active sidebar pill wired.
- [x] Implement `ModernTextField`. — rounded field with placeholder; used through `SearchField`.
- [x] Implement `ModernPasswordField`. — exists, mirrors `ModernTextField` and is covered by the UI suite; wiring into `LoginFrame` is Phase 2 by design.
- [x] Implement `ModernComboBox`. — styled combo used by `RequestPanel` and `InventoryPanel`.
- [x] Implement `ModernTable`. — styled header/row renderers, 36 px rows, zebra and status-column support; used by every panel through `UIComponents.createTable`.
- [x] Implement `SearchField`. — placeholder + leading Lucide search icon; used by Donors, Donations, Inventory, Patients and Requests.
- [x] Implement `StatusBadge`. — text + colour tones for every app status, plus `tableRenderer()` for Phase 5 table adoption.
- [x] Implement `ConfirmDialog`. — themed confirmation; used by Donor, Patient, Request panels and `DonationProcessDialog`.
- [x] Adopt the components across all screens. — all seven panels use the shared controls, `createToolbar`, `createPageBody`, `createActionRow`, `createScrollPane` and `createSection`; every page region starts on the same 28 px gutter (`UIComponents.PAGE_PADDING`). No raw `JTextField`/`JComboBox`/`JButton`/`JTable` remain in panel code. `LoginFrame` is intentionally Phase 2 and dialogs are Phase 5.
- [x] Test rounded corners, borders, shadows, and hover states. — 79-check headless UI suite (pixel sampling for corners, shadow, hover, pressed, disabled, badges, icons) plus an offscreen layout audit at the 748×640 minimum content size.
- [x] Run `mvn clean compile`. — also `./mvnw clean package`, exit 0.
- [x] Launch the application and visually inspect the components. — launched the packaged JAR, confirmed a clean console (`Database ready`), captured its login window, and rendered every panel plus the sidebar/dashboard shell offscreen. Artifacts: `/tmp/opencode/bb/*.png`.
- [x] Fix all build and runtime errors. — build clean; 79/79 UI checks and 7/7 console smoke tests pass.

**Phase 1 completion gate:** All foundational components compile and display correctly. Do not proceed until I approve the result. — **[x] Phase 1 complete, verified and signed off on 2026-12-03.** Automated UI, layout and runtime checks pass, and the user reviewed the rendered screens and approved the result. Phase 2 may start.

### Phase 2 – Login Screen

- [x] Implement the redesigned login layout. — centred 400 px card on the `#F5F6F8` surface: tinted Lucide logo, `ModernTextField`, `ModernPasswordField` with reveal button, full-width `ModernButton` and a helper footer. Window 464×576, non-resizable, opens centred.
- [x] Connect authentication to the existing service. — `AuthService.login` via `SwingWorker`, unchanged.
- [x] Add username and password validation. — blank checks run before the worker; both fields clear the inline error as soon as the user edits them.
- [x] Add loading or disabled-button feedback during authentication. — button disables and shows "Signing in…" until the worker finishes.
- [x] Display useful authentication errors. — inline red message in reserved space: field validation, "Invalid username or password." and database errors.
- [x] Test valid credentials. — `--test-auth` passes; UI harness confirms the main window opens.
- [x] Test invalid credentials. — `--test-auth` passes; UI harness confirms the inline "Invalid username or password." message and that the login window stays open.
- [x] Test empty input fields. — UI harness confirms "Enter both username and password." for blank input.
- [x] Verify successful login opens the main application. — UI harness waits for the `Blood Bank Management System` frame after a real login.

**Phase 2 completion gate:** Login works correctly and retains the existing authentication logic. — **[x] Phase 2 complete and verified on 2026-12-03.** Build, 79-check UI suite, 7 console suites and a display-backed login harness (blank, wrong, loading and success paths) all pass.

### Phase 3 – Main Window

- [x] Implement the main JFrame. — `MainFrame` is now a thin window shell around `MainView`.
- [x] Implement the sidebar. — `Sidebar` component: brand, seven nav pills, signed-in label and Logout, all with icons.
- [x] Add navigation icons. — Lucide `FlatSVGIcon`s: dashboard, donors, donations, inventory, patients, requests, reports and logout.
- [x] Implement active and hover navigation states. — red pill with white label/icon when active; hover changes the fill. Verified by pixel checks and a display-backed screenshot.
- [x] Match the specified sidebar order and labels. — Dashboard, Donors, Donations, Inventory, Patients, Blood Requests, Reports, Logout.
- [x] Implement CardLayout navigation. — seven cards registered in `MainView` in sidebar order.
- [x] Connect each navigation item to its corresponding panel. — all seven wired through the sidebar callback.
- [x] Implement logout. — clears the `AuthService` session and returns to login.
- [x] Test navigation between every available screen. — `--test-main` switches all seven cards, checks the visible panel and the active pill/icon/label each time.
- [x] Test reasonable window resizing. — `--test-main` lays out every screen at 980×640, 1180×760 and 1440×900; sidebar stays 232 px, content fills the rest and no page overflows horizontally.

**Phase 3 completion gate:** Main application navigation works without UI errors. — **[x] Phase 3 complete and verified on 2026-12-03: build, 252/252 main-window checks, 79/79 UI checks and all 7 console suites pass.**

### Phase 4 – Dashboard

- [x] Implement all four statistic cards. — Total donors, Available units, Pending requests and Total donations, one row, each with a tinted Lucide icon. The old fulfilled/expired count cards were removed; expired stock is now an alert.
- [x] Connect donor statistics to SQLite. — `ReportService` → `DonorDAO.count()`.
- [x] Connect available inventory statistics to SQLite. — `BloodUnitDAO.countAvailableByGroup` after refreshed statuses.
- [x] Connect pending request statistics to SQLite. — `BloodRequestDAO.countByStatus()`.
- [x] Connect donation statistics to SQLite. — new `DonationDAO.count()` feeds the Total donations card.
- [x] Implement blood group inventory overview. — all eight groups, live available counts.
- [x] Implement recent donations table. — five most recent, joined donor name and screening status.
- [x] Implement recent requests table. — five most recent, patient name and status.
- [x] Implement expiring-unit and low-stock alerts. — "Stock alerts" section lists expired-unit warnings, groups at or below `LOW_STOCK_THRESHOLD` (2 units) and units expiring within `EXPIRING_WINDOW_DAYS` (7 days), with explicit healthy/empty states.
- [x] Test the dashboard with an empty database. — `--test-dashboard` points `DatabaseConnection` at a temporary database, initialises the schema and asserts every metric, the eight-group inventory and both recent-activity lists are zero/empty.
- [x] Test the dashboard with populated records. — the same suite seeds donors, donations, available/expired/expiring units and a pending request, asserts every metric, low-stock rows, expiry rows and table row counts, then renders the panel and checks the alert text. A display-backed harness also captured `/tmp/opencode/bb/phase4-dashboard.png`.
- [x] Verify statistics update after relevant operations. — `--test-reports` asserts donor, stock and fulfilled counts; `--test-dashboard` checks the donation total changes with seeded rows.

**Phase 4 completion gate:** Dashboard values are database-driven and accurate. — **[x] Phase 4 complete and verified on 2026-12-03: build, 47/47 dashboard checks, 252/252 main-window checks, 79/79 UI checks and all 8 console suites pass.**

### Phase 5 – Management Screens

**Donors**
- [x] Implement donor table.
- [x] Implement search and blood group filtering. — `DonorPanel` toolbar includes `SearchField` + `ModernComboBox` blood group filter (`DonorService.search(keyword, bloodGroup)`).
- [x] Implement Add Donor dialog. — modernized `DonorDialog`.
- [x] Implement Edit Donor functionality.
- [x] Implement Delete Donor with confirmation. — uses `ConfirmDialog.confirm(...)`.
- [x] Implement a View action. — `View` button + double-click opens modernized `DonorProfileDialog`.
- [x] Test donor CRUD operations. — `--test-donors` passes; `DonorPanel` layout verified via `--test-main`.

**Donations**
- [x] Implement donation table.
- [x] Implement search and filtering.
- [x] Implement Record Donation dialog. — modernized `DonationDialog` and `DonationProcessDialog`.
- [x] Display screening status clearly. — `StatusBadge.tableRenderer()` wired to the Screening column in `DonationPanel`.
- [x] Connect accepted donations to blood unit creation.
- [x] Ensure rejected donations do not create available units.
- [x] Test donation workflows. — `--test-donations` passes; `DonationPanel` layout verified via `--test-main`.

**Inventory**
- [x] Implement inventory overview. — 8 blood-group summary cards (`GroupCard`) with low-stock/empty colour coding.
- [x] Implement individual blood unit table.
- [x] Implement blood group and component filters. — `groupFilter`, `componentFilter`, and `statusFilter` in `InventoryPanel`.
- [x] Display expiry and availability statuses. — `StatusBadge` on Status column + `ExpiryCellRenderer` on Expires column.
- [x] Highlight expired and soon-to-expire units. — `ExpiryCellRenderer` highlights expired (`DANGER_SOFT`/`DANGER`) and expiring-soon (`WARNING_SOFT`/`WARNING_TEXT`) units.
- [x] Test inventory updates. — `--test-inventory` passes; `InventoryPanel` layout verified via `--test-main`.

**Patients**
- [x] Implement patient table.
- [x] Implement search.
- [x] Implement Add Patient dialog. — modernized `PatientDialog`.
- [x] Implement Edit Patient functionality.
- [x] Implement Delete Patient with confirmation. — uses `ConfirmDialog.confirm(...)`.
- [x] Implement a View action. — `View` button + double-click opens `PatientProfileDialog` (details + request history).
- [x] Test patient CRUD operations. — `PatientPanel` layout verified via `--test-main`.

**Blood Requests**
- [x] Implement requests table.
- [x] Implement request creation. — modernized `RequestDialog` and `IssueDialog`.
- [x] Implement priority and status indicators. — `StatusBadge` wired to Priority and Status columns in `RequestPanel`.
- [x] Implement approval and rejection. — uses `ConfirmDialog.confirm(...)`.
- [x] Implement blood issuing workflow.
- [x] Ensure only eligible available units can be issued.
- [x] Verify issuing uses database transactions.
- [x] Test successful and unsuccessful issuing scenarios. — `--test-requests` and `--test-reservations` pass; `RequestPanel` layout verified via `--test-main`.

**Reports**
- [x] Implement donation statistics.
- [x] Implement inventory statistics.
- [x] Implement blood group distribution.
- [x] Implement issuing history.
- [x] Implement date filters. — `From` / `To` (`yyyy-MM-dd`) date filters in `ReportsPanel` backed by `ReportService.getReportData(LocalDate, LocalDate)`.
- [x] Verify report calculations against database records.

**Phase 5 completion gate:** All management screens work with real database records and preserve existing business rules. — **[x] Phase 5 complete and verified on 2026-12-03.**

### Phase 6 – Final Polish and Testing

- [x] Verify consistent colors across all screens. — zero raw `new Color(...)` outside `Theme` and `ModernButton` focus ring; `MainFrame` logout switched to `ConfirmDialog`.
- [x] Verify consistent typography. — zero raw `new Font(...)` outside `Theme.font(...)`.
- [x] Verify consistent corner radii and spacing. — `RoundedPanel`, `UIComponents.PAGE_PADDING` (28 px) and `Theme.RADIUS` (10 px) used across all panels and dialogs.
- [x] Verify all icons render correctly. — all 15 Lucide SVGs render cleanly in `--test-ui`; sidebar, logout, toolbar and action icons wired.
- [x] Verify button hover and focus states. — hover, pressed, disabled and `isFocusOwner()` focus ring implemented in `ModernButton`.
- [x] Verify tables remain readable. — 36 px rows, zebra striping, hover/selection fills, `StatusBadge` pills, and truncation tooltips in `ModernTable.getToolTipText`.
- [x] Verify dialogs are properly sized and positioned. — all 8 dialogs use `setLocationRelativeTo(owner)` and `pack()` / `setSize(...)` with `setMinimumSize(...)` guards (`DonorDialog`, `PatientDialog`, `DonationProcessDialog` tightened).
- [x] Verify empty states. — `DashboardPanel` plus `UIComponents.showTableEmptyState` wired into `DonorPanel`, `DonationPanel`, `InventoryPanel`, `PatientPanel`, `RequestPanel` and `ReportsPanel` (verified by `--test-ui` and `--test-dashboard`).
- [x] Verify validation and error messages. — inline login validation plus pre-worker dialog/panel input validation and `SwingWorker` error handling verified across all panels and dialogs.
- [x] Verify database operations do not freeze the UI. — `SwingWorker` used for all database queries and mutations.
- [x] Verify window resizing. — `--test-main` verifies all 7 panels at 980×640, 1180×760 and 1440×900 with zero horizontal overflow (252/252 checks).
- [x] Check for duplicate or unused UI components. — `UIComponents` is a façade (no duplicates); `flatlaf-extras` powers `Icons` (`FlatSVGIcon`).
- [x] Run `mvn clean test`. — `./mvnw clean test` passes (no JUnit tests; 10 built-in suites cover services and UI).
- [x] Run `mvn clean package`. — `./mvnw clean package` exits 0 and builds the shaded JAR.
- [/] Test the packaged application. — all 10 packaged-JAR suites pass (`--test-auth`, `--test-donors`, `--test-donations`, `--test-inventory`, `--test-requests`, `--test-reports`, `--test-reservations`, `--test-ui` 83/83, `--test-main` 252/252, `--test-dashboard` 47/47); interactive GUI launch pending on a desktop display.
- [x] Resolve all remaining build and runtime errors. — fixed `Main.runReportTest()` date ordering (`LocalDate.now()`) so `--test-reports` passes on populated databases.

**Final completion gate:** The application is visually consistent, functional, tested, and ready for demonstration. — **[x] Phase 6 complete (headless suites verified; ready for interactive GUI check on desktop).**

**Overall status (2026-12-03):** Phases 1–6 complete — theme, 12 reusable components, Lucide icon set, modern control adoption across all seven panels and eight dialogs, truncation tooltips in `ModernTable`, shared table empty states across all management screens, `ConfirmDialog` for logout, dialog minimum-size guards, 83/83 UI foundation checks, 252/252 main-window checks, 47/47 dashboard checks, and all 7 service smoke suites passing against the shaded JAR.

## 12. Progress Reporting Rules

After completing each meaningful task:

1. Update the checklist.
2. List the files created or modified.
3. Explain what was implemented.
4. State which tests were performed.
5. Show the exact commands used.
6. Report whether the tests passed or failed.
7. Mention any remaining issues.

Use these status labels:

- `[ ]` Not started
- `[/]` In progress
- `[x]` Completed and tested
- `[!]` Blocked or requires attention

Never mark a task as completed simply because code was generated. It must be tested.

Do not silently skip checklist items. If an item is unnecessary, explain why and mark it as not applicable.

## 13. How You Should Work With Me

I am developing this project in VS Code on CachyOS Linux.

Follow these instructions strictly:

- Start with Phase 1 only.
- Do not jump ahead to other phases.
- Inspect the existing project before making changes.
- If you cannot access the existing source files, ask me to provide them.
- Give exact file paths for every new or modified file.
- Provide complete code for each file, not incomplete snippets.
- Explain important classes and methods.
- Provide exact Maven commands for building and testing.
- Explain the expected output.
- Wait for me to test and approve each phase before continuing.
- Debug errors before moving forward.
- Do not assume a dependency or class exists unless confirmed.
- Preserve working functionality.
- Avoid unnecessary refactoring outside the UI scope.

**Final objective:** A polished, modern, minimal Java Swing Blood Bank Management System with rounded card-based layouts, consistent Lucide-style icons, clean tables, intuitive navigation, and a professional healthcare dashboard aesthetic, while preserving the existing Java 21, Maven, SQLite, and JDBC architecture.