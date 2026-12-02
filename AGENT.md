# Blood Bank Management System – Modern UI Implementation Prompt

Act as a senior Java Swing developer and UI/UX designer. Your task is to design and implement a clean, modern, professional desktop interface for my existing **Blood Bank Management System**.

## 1. Existing Project Requirements

The application uses:

- **Language:** Java 21
- **GUI:** Java Swing
- **IDE:** Visual Studio Code
- **Build system:** Maven
- **Database:** SQLite
- **Database connectivity:** JDBC
- **Password hashing:** jBCrypt
- **Architecture:** UI → Service → DAO → Database

Do not migrate the application to JavaFX, Spring Boot, or another framework. Keep the project entirely in Java.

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
- Responsive layouts that adapt to reasonable desktop window sizes.

Avoid excessive gradients, unnecessary animations, oversized headings, and decorative elements that reduce usability.

## 3. Required Libraries

Use the following libraries where appropriate:

### FlatLaf

Use FlatLaf to modernize the default Swing controls.

- Prefer the FlatLaf IntelliJ Light theme.
- Configure the global UI defaults.
- Set consistent fonts, component heights, borders, and spacing.
- Keep the application visually consistent across all screens.

### Icons

Use Lucide-style line icons.

Suitable icons include:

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

Use a Java-compatible icon solution. Prefer a library that supports SVG rendering or another reliable way to render consistent vector icons.

Do not use emoji as application icons.

## 4. Main Application Layout

Create a reusable main window using `JFrame`.

The layout should contain three main areas:

### A. Sidebar

A dark sidebar on the left.

Include:

- Application logo and name: BloodBank
- Dashboard
- Donors
- Donations
- Inventory
- Patients
- Blood Requests
- Reports
- Settings
- Logout

Design requirements:

- Dark charcoal background.
- White or muted grey navigation labels.
- Lucide-style icons.
- Rounded active navigation item.
- Red accent for the active item.
- Consistent spacing between navigation items.
- Clear hover states.

### B. Top Header

The main content area should have a top header containing:

- Current page title.
- Short contextual subtitle where appropriate.
- Search functionality where relevant.
- Notification icon if implemented.
- Admin profile/menu.

Keep the header minimal and avoid unnecessary controls.

### C. Main Content Area

Use `CardLayout` to switch between different application screens.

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

- A relevant icon.
- A clear numerical value.
- A descriptive label.
- A subtle accent treatment.

Below the statistic cards, include:

- Blood inventory overview by blood group.
- Recent donations table.
- Recent blood requests table.
- Low-stock or expiring-unit alerts.

All displayed information must come from SQLite through the existing DAO and service layers. Do not hardcode dashboard statistics or sample records into the production application.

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
- Add/edit donor dialogs with consistent styling.

### Donation Management

- Donation records table.
- Search and filtering.
- Record Donation action.
- Donation date, donor, quantity, and screening status.
- Clear status indicators for Pending, Accepted, and Rejected.

### Blood Inventory

- Inventory overview cards or summary.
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
- `TopHeader`
- `StatusBadge`
- `SearchField`
- `ConfirmDialog`

Use custom painting with `Graphics2D`, antialiasing, and rounded shapes where needed.

Keep the component implementations reusable and maintainable.

Avoid putting all UI code inside one large JFrame class.

## 8. Technical Implementation Rules

Follow these rules strictly:

1. Keep SQL queries out of Swing event listeners.
2. Keep business logic out of UI classes.
3. Use the existing DAO and service layers.
4. Use `SwingWorker` for database operations that could block the UI.
5. Update Swing components on the Event Dispatch Thread.
6. Use `CardLayout` for screen navigation.
7. Use `JTable` with custom renderers for styled tables.
8. Use `JDialog` for add/edit forms and confirmation dialogs.
9. Use `try-with-resources` for JDBC resources.
10. Use prepared statements for database queries.
11. Maintain existing database relationships and business rules.
12. Do not break existing functionality while redesigning the interface.

Use meaningful class names and separate UI components into appropriate packages.

## 9. Project Structure

Keep the existing layered architecture.

A suitable UI package structure is:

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
│   ├── Sidebar.java
│   └── TopHeader.java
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

Adjust the structure if the existing project already has equivalent classes. Do not create duplicate implementations.

## 10. Implementation Workflow

Implement the redesign incrementally.

Do not generate the entire application at once.

Follow this order:

**Phase 1 – UI Foundation**
- Add required Maven dependencies.
- Configure FlatLaf.
- Configure the global color palette and fonts.
- Implement reusable rounded panels, buttons, fields, and status badges.
- Test the application.

**Phase 2 – Login Screen**
- Implement the redesigned login screen.
- Connect it to the existing authentication service.
- Test successful and unsuccessful login attempts.

**Phase 3 – Main Window**
- Implement the sidebar.
- Implement the top header.
- Implement CardLayout navigation.
- Test navigation between screens.

**Phase 4 – Dashboard**
- Implement statistic cards.
- Connect real database statistics.
- Implement inventory overview and recent activity tables.

**Phase 5 – Management Screens**
- Redesign Donors.
- Redesign Donations.
- Redesign Inventory.
- Redesign Patients.
- Redesign Blood Requests.
- Redesign Reports.

**Phase 6 – Final Polish**
- Test all interactions.
- Check window resizing.
- Check table readability.
- Check form validation.
- Check error and empty states.
- Fix inconsistent spacing, alignment, and styling.

## 11. How You Should Work With Me

I am developing this project in **VS Code on CachyOS Linux**.

I want to implement the project step by step, so follow these instructions:

- Start with Phase 1 only.
- Do not jump ahead to other phases.
- Before modifying existing files, ask me to provide them if you cannot see their current contents.
- Give me the exact file paths for every new or modified file.
- Provide complete code for each file, not incomplete snippets.
- Explain what each important class and method does.
- Provide the exact Maven commands needed to build and test.
- Explain the expected output.
- Wait for me to test the implementation and share any errors before moving forward.
- If something fails, debug it before continuing.
- Do not assume a dependency or class exists unless we have confirmed it.

**Final objective:** A polished, modern, minimal Java Swing Blood Bank Management System with rounded card-based layouts, consistent Lucide-style icons, clean tables, intuitive navigation, and a professional healthcare dashboard aesthetic, while preserving the existing Java, Maven, SQLite, and JDBC architecture.
