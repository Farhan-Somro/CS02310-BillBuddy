# BillBuddy — Smart Roommate Expense Splitter

BillBuddy is a native Android app (Java) that lets roommates, hostel students and friends on trips record shared
expenses, see who owes whom, and settle up with the fewest possible payments. Data is stored securely in Firebase.

> Semester project for **Mobile Application Development (CS02310)**, The University of Lahore — Department of
> Software Engineering, Fall 2026 · Section **[Section]** · Instructor **[Instructor Name]**
>
> Repository: https://github.com/Farhan-Somro/CS02310-BillBuddy

| Team member | SAP ID |
|---|---|
| Farhan Javed | 70144772 |
| Taha Akbar | 70150268 |

<p>
<img src="docs/screenshots/01_splash.png" width="160">
<img src="docs/screenshots/04_expenses_home.png" width="160">
<img src="docs/screenshots/06_expense_details.png" width="160">
<img src="docs/screenshots/07_add_expense.png" width="160">
<img src="docs/screenshots/13_balances.png" width="160">
</p>

## Features

- **Accounts** — sign up, login, forgot password and logout with Firebase Authentication; the app checks the
  login state on start.
- **Groups** — create groups (e.g. "Flat 302 Johar Town") with member names; edit or delete them (deleting a group
  also deletes its expenses).
- **Shared groups** — every group has a 6-character invite code. Share it from the app (WhatsApp, SMS, …);
  roommates enter it under *Groups → Join group*, pick which member they are, and from then on everyone sees the same
  expenses and balances live on their own phone. The owner can delete the group; other members can leave it.
- **Expenses (full CRUD)** — add, view details, edit and delete expenses with amount, title, category, payer,
  people in the split, date and notes. Delete always asks for confirmation.
- **List, search and filter** — live list (RecyclerView + CardView) with text search, category chips and
  monthly / all-time totals.
- **Balances & settle up** — each member's net balance and the minimum set of payments to settle everyone;
  "Mark paid" records a repayment that can be undone.
- **Profile** — edit display name, choose currency (PKR by default), send feedback (Realtime Database), log out.
- **Design** — Material 3 indigo/violet theme, gradient headers, wave UI, animated splash, custom launcher icon,
  dark mode, online images loaded with Glide.

## Lab coverage (Lab 1 – Lab 12)

| Lab | Where it is used |
|---|---|
| 1 & 2 — Java | `Expense`, `Group`, `User` model classes; `ArrayList`, `HashMap`, `LinkedHashMap`; try-catch around Firestore/RTDB writes and number parsing |
| 3 — First app | XML layouts, `findViewById`, `setOnClickListener`, Toast messages everywhere |
| 4 — ImageView, Intent, lifecycle, wave UI | Local logo images and Glide online banners (`ExpenseDetailsActivity`); back navigation; `onResume()` refresh; `wave_bg.xml` on Login/Sign Up |
| 5 — Splash, icon, SignUp/SignIn | Animated `SplashActivity`, custom `ic_launcher`, validated forms, email passed with `putExtra()` / `getStringExtra()` |
| 6 — Bottom navigation | `HomeActivity` with `BottomNavigationView` and 4 fragments via `FragmentManager` |
| 7 — RecyclerView | `ExpenseAdapter`, `GroupAdapter` (Adapter + ViewHolder, CardView items, item clicks); ScrollView forms |
| 8 — Intents & SharedPreferences | `Expense` / `Group` passed through Intents; session and currency in SharedPreferences |
| 9 — Realtime Database | Feedback saved under `/feedback` (`ProfileFragment`) |
| 10 — Firestore | Data from EditTexts saved and read back; live updates with `addSnapshotListener()` |
| 11 — Firebase Auth | Register, login, password reset, auth check in `SplashActivity`, logout, profile in `users/{uid}` |
| 12 — Firestore CRUD | Full CRUD on expenses and groups, AlertDialog before delete, search + category filter |

## Tools and database

- Android Studio, Java 11, Gradle (Kotlin DSL), min SDK 24 / target SDK 34
- Material Components 1.11 (Material 3), RecyclerView, CardView, Glide 4.16
- Firebase Authentication, Cloud Firestore (`users`, `groups`, `expenses`, `invites`), Realtime Database (`feedback`)
- SharedPreferences (`BillBuddyPrefs` session, `BillBuddySettings` currency)
- Security rules: [`firestore.rules`](firestore.rules) and [`database.rules.json`](database.rules.json)
- JUnit tests for the balance maths: `app/src/test/.../BalanceCalculatorTest.java`

## Project structure

```
app/src/main/java/com/example/billbuddy/
  SplashActivity, LoginActivity, SignUpActivity, HomeActivity
  ExpensesFragment, GroupsFragment, BalancesFragment, ProfileFragment
  AddExpenseActivity, ExpenseDetailsActivity, AddGroupActivity, EditGroupActivity
  ExpenseAdapter, GroupAdapter            (RecyclerView)
  Expense, Group, User                    (models)
  JoinGroupActivity, SharedData           (shared groups: join by code, live shared data)
  BalanceCalculator, UiUtils              (logic and helpers)
docs/                                     (document, slides, diagrams, screenshots and their build scripts)
```

## How to run

1. Install **Android Studio** (with JDK 17+) and clone this repository:
   `git clone https://github.com/Farhan-Somro/CS02310-BillBuddy.git`
2. Open the project folder in Android Studio and let Gradle sync.
3. `app/google-services.json` is already connected to the BillBuddy Firebase project. To use your own Firebase
   project instead: create one, add an Android app with package `com.example.billbuddy`, download its
   `google-services.json` into `app/`, enable **Email/Password** sign-in, create **Cloud Firestore** and
   **Realtime Database**, and paste `firestore.rules` and `database.rules.json` into their Rules tabs.
4. Run the **app** configuration on an emulator or phone (Android 7.0+), or build from the command line:
   ```
   ./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
   ./gradlew testDebugUnitTest    # unit tests
   ```
5. Sign up with any email and password, create a group, then add expenses.
6. To share a group: open it with the ✏️ button, tap **Share** next to the invite code, and have your roommate enter
   the code under **Groups → Join group** on their phone.

## Download

The latest APK is on the [Releases page](https://github.com/Farhan-Somro/CS02310-BillBuddy/releases/latest).

## Screenshots

| | | | |
|---|---|---|---|
| ![](docs/screenshots/01_splash.png) | ![](docs/screenshots/02_login.png) | ![](docs/screenshots/03_signup.png) | ![](docs/screenshots/04_expenses_home.png) |
| Splash | Login | Sign up | Expenses |
| ![](docs/screenshots/06_expense_details.png) | ![](docs/screenshots/07_add_expense.png) | ![](docs/screenshots/09_delete_confirm.png) | ![](docs/screenshots/10_groups.png) |
| Details | Add expense | Delete confirm | Groups |
| ![](docs/screenshots/12_edit_group.png) | ![](docs/screenshots/13_balances.png) | ![](docs/screenshots/14_settle_dialog.png) | ![](docs/screenshots/15_profile.png) |
| Edit group | Balances | Mark paid | Profile |
| ![](docs/screenshots/16_invite_code.png) | ![](docs/screenshots/17_share_sheet.png) | ![](docs/screenshots/18_join_group.png) | |
| Invite code | Share invite | Join group | |

## Documents

- Project document: `docs/CS02310_MAD_Section_BillBuddy_Document.pdf` (rebuild with `python docs/build_document.py`)
- Slides: `docs/CS02310_MAD_Section_BillBuddy_Slides.pptx` (rebuild with `python docs/build_slides.py`)
- Diagrams: `docs/diagrams/` (`python docs/diagrams/make_diagrams.py`)
