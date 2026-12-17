"""Builds the BillBuddy project document (HTML with fixed A4 pages) for printing to PDF.

Run:  python docs/build_document.py
Then: chrome --headless --print-to-pdf (see docs/build_docs.sh)
Edit TEAM / SECTION / INSTRUCTOR / GITHUB below and rebuild.
"""
import html
import os

HERE = os.path.dirname(os.path.abspath(__file__))

# ------------------------------------------------------------------ project facts (edit these)
APP = "BillBuddy"
TAGLINE = "Smart Roommate Expense Splitter"
COURSE = "Mobile Application Development (CS02310)"
SECTION = "[Section]"
INSTRUCTOR = "[Instructor Name]"
TEAM = [("Farhan Javed", "70144772"), ("Taha Akbar", "70150268")]
GITHUB = "https://github.com/Farhan-Somro/CS02310-BillBuddy"
TERM = "Fall 2026 · BS Software Engineering · 7th Semester"

E = html.escape


# ------------------------------------------------------------------ helpers
pages = []      # list of (html, show_footer)
toc = []        # (number, title, page)


def page(body, footer=True, cls=""):
    pages.append((f'<section class="page {cls}">{body}</section>', footer))
    return len(pages)  # 1-based page number


def h1(num, title, pg):
    toc.append((num, title, pg))
    return f'<h1><span class="num">{num}</span>{E(title)}</h1>'


def ul(items):
    return "<ul>" + "".join(f"<li>{i}</li>" for i in items) + "</ul>"


def table(head, rows, cls=""):
    th = "".join(f"<th>{h}</th>" for h in head)
    tr = "".join("<tr>" + "".join(f"<td>{c}</td>" for c in r) + "</tr>" for r in rows)
    return f'<table class="{cls}"><thead><tr>{th}</tr></thead><tbody>{tr}</tbody></table>'


def usecase(name, actor, pre, flow, alt, post):
    rows = [("Use case name", f"<b>{name}</b>"), ("Actor", actor), ("Precondition", pre),
            ("Main flow", "<ol>" + "".join(f"<li>{s}</li>" for s in flow) + "</ol>"),
            ("Alternate flow", alt), ("Postcondition", post)]
    body = "".join(f"<tr><th>{a}</th><td>{b}</td></tr>" for a, b in rows)
    return f'<table class="uc"><tbody>{body}</tbody></table>'


# ------------------------------------------------------------------ 1. Title page
team_rows = "".join(f"<tr><td>{E(n)}</td><td>{s}</td></tr>" for n, s in TEAM)
title_pg = page(f"""
<div class="title">
  <div class="uni">The University of Lahore</div>
  <div class="dept">Faculty of Information Technology · Department of Software Engineering</div>
  <div class="logo"><img src="../app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" alt=""><img class="glyph" src="diagrams/logo.svg" alt=""></div>
  <div class="app">{APP}</div>
  <div class="tag">{TAGLINE}</div>
  <div class="kind">Semester Project Document</div>
  <table class="meta">
    <tr><th>Course</th><td>{COURSE}</td></tr>
    <tr><th>Section</th><td>{SECTION}</td></tr>
    <tr><th>Programme</th><td>{TERM}</td></tr>
    <tr><th>Instructor</th><td>{INSTRUCTOR}</td></tr>
    <tr><th>GitHub repository</th><td class="link">{GITHUB}</td></tr>
  </table>
  <table class="team"><thead><tr><th>Team member</th><th>SAP ID</th></tr></thead><tbody>{team_rows}</tbody></table>
</div>""", footer=False, cls="cover")
toc.append(("1", "Title", title_pg))

# ------------------------------------------------------------------ TOC placeholder (filled at the end)
toc_index = len(pages)
pages.append(("", True))

# ------------------------------------------------------------------ 2. Introduction
pg = len(pages) + 1
page(h1("2", "Introduction", pg) + """
<h2>2.1 The problem</h2>
<p>Students and young professionals who share a flat, a hostel room or a trip spend money together every day:
one person pays the rent, another buys groceries, a third pays the electricity bill. These payments are usually
remembered in a WhatsApp chat or on paper. After a few weeks nobody is sure who paid what, and settling up turns
into long calculations and, often, arguments between friends.</p>
<p>The calculation itself is also harder than it looks. If four roommates have each paid for different things,
working out the <i>fewest</i> payments that make everyone even is not obvious, so people end up sending
money back and forth more times than necessary.</p>

<h2>2.2 Who the users are</h2>
<ul>
<li><b>Roommates</b> sharing a flat or house (rent, utilities, groceries, internet).</li>
<li><b>Hostel students</b> who share mess bills and daily food.</li>
<li><b>Friends on a trip</b> who split hotel, fuel and food costs.</li>
</ul>

<h2>2.3 Why a mobile app is the right solution</h2>
<p>Shared expenses happen away from a computer: at a shop, a restaurant or a fuel station. A phone is always with
the user, so an expense can be recorded the moment it is paid. Because the data is stored in the cloud
(Firebase), it is safe even if the phone is lost, and it is available again after logging in on another device.
Live updates mean the balances on screen are always current.</p>

<h2>2.4 Overview of the main features</h2>
<ul>
<li>Secure sign up, login, password reset and logout with <b>Firebase Authentication</b>.</li>
<li>Create <b>groups</b> (e.g. "Flat 302 Johar Town", "Murree Trip") with member names.</li>
<li><b>Add, view, edit and delete expenses</b> with amount, title, category, payer, people in the split, date and notes.</li>
<li>Expense list with <b>search</b>, <b>category filter chips</b> and monthly / all-time totals.</li>
<li><b>Balances</b> screen that shows who owes whom and a <b>settle-up plan</b> with the minimum number of payments.</li>
<li>"Mark paid" records a repayment; it can be undone.</li>
<li><b>Profile</b> with editable display name, currency preference (PKR by default) and a feedback form stored in
<b>Firebase Realtime Database</b>.</li>
<li>Modern Material 3 design with a gradient theme, wave UI, dark mode and online images loaded with <b>Glide</b>.</li>
</ul>
""")

# ------------------------------------------------------------------ 3 + 4. Aim & objectives
pg = len(pages) + 1
page(h1("3", "Aim of project", pg) + """
<div class="aim">To develop a native Android application that lets roommates and friends record shared expenses in
one place, automatically calculates how much each person owes, and suggests the fewest payments needed to settle
all debts, with data stored securely in the cloud.</div>
""" + h1("4", "Objectives of project", pg) + """
<ol class="obj">
<li><b>Develop</b> secure user registration, login, password reset and logout using Firebase Authentication,
with an auth-state check on app start.</li>
<li><b>Implement</b> full CRUD (create, read, update, delete) for expenses and groups on Cloud Firestore, with
input validation and a confirmation dialog before every delete.</li>
<li><b>Display</b> all expenses in a RecyclerView with CardView items that update live through
<code>addSnapshotListener()</code>, and open a detail screen when a record is tapped.</li>
<li><b>Provide</b> search by text and filtering by category so that a user can find any expense quickly.</li>
<li><b>Calculate</b> each member's net balance and generate an optimised settle-up plan (at most <i>n − 1</i>
payments for <i>n</i> people), verified with JUnit unit tests.</li>
<li><b>Store</b> the login session and user settings (such as the currency) in SharedPreferences, and app feedback
in Firebase Realtime Database.</li>
<li><b>Design</b> a clean, consistent Material 3 interface with a single colour theme, bottom navigation,
splash animation, wave background, custom launcher icon and dark-mode support.</li>
<li><b>Protect</b> user data with Firestore and Realtime Database security rules so that each user can access
only the records they created.</li>
</ol>
""")

# ------------------------------------------------------------------ 5. Scope
pg = len(pages) + 1
page(h1("5", "Scope of project", pg) + """
<div class="cols">
<div><h2>5.1 In scope</h2>
<ul>
<li>Email/password accounts (sign up, login, reset, logout)</li>
<li>Groups: create, rename, change members, delete (also deletes its expenses)</li>
<li>Expenses: add, view list, view details, edit, delete</li>
<li>Equal split between any selected members</li>
<li>Categories: Food, Groceries, Rent, Utilities, Travel, Entertainment, Shopping, Other</li>
<li>Search and category filter; monthly and all-time totals</li>
<li>Net balances and minimum-payment settle-up plan</li>
<li>Recording and undoing settlements</li>
<li>Profile: display name, currency, feedback, logout</li>
<li>Light and dark theme</li>
</ul></div>
<div><h2>5.2 Out of scope</h2>
<ul>
<li>Real money transfers (JazzCash, Easypaisa, bank)</li>
<li>Unequal splits (by percentage or exact amounts)</li>
<li>Sharing one group live between several user accounts (each user manages their own groups)</li>
<li>Receipt photos and OCR</li>
<li>Push notifications and reminders</li>
<li>Currency conversion between different currencies</li>
<li>iOS and web versions</li>
</ul></div>
</div>
""" + table(["Item", "Details"], [
    ("Target users", "Roommates, hostel students and friends on trips, mainly in Pakistan (default currency PKR)."),
    ("Platform", "Native Android, written in Java with XML layouts, built in Android Studio."),
    ("Android version", "Minimum SDK 24 (Android 7.0) · Target / compile SDK 34 (Android 14)."),
    ("Database", "Cloud Firestore (users, groups, expenses) · Firebase Realtime Database (feedback) · "
                 "SharedPreferences (session and settings)."),
    ("Authentication", "Firebase Authentication with email and password."),
    ("Hosting / cost", "Firebase Spark (free) plan; Firestore in asia-south1 (Mumbai), Realtime Database in "
                       "asia-southeast1 (Singapore)."),
]) + """
<h2>5.3 Known limitations</h2>
<ul>
<li>Group members are stored as names, so other members cannot log in and see the same group on their own phones.</li>
<li>An internet connection is needed for first login; Firestore's offline cache shows the last loaded data when offline.</li>
<li>If a member is renamed, older expenses keep the old name (the Balances screen still includes it).</li>
<li>Banner images on the details screen need internet; a local gradient image is shown when offline.</li>
</ul>
""")

# ------------------------------------------------------------------ 6. Use cases
pg = len(pages) + 1
page(h1("6", "Use cases", pg) + """
<p>The diagram shows the one human actor (the <b>User</b>) and three system actors provided by Firebase. Use cases on
the right write data to a Firebase service; the read-only use cases on the left receive their data live from
Cloud Firestore. «extend» marks optional steps that start from another use case.</p>
<figure class="diagram"><img src="diagrams/use_case_diagram.png" alt="Use case diagram">
<figcaption>Figure A — BillBuddy use case diagram</figcaption></figure>
""")

ucs = [
    usecase("Register", "New user, Firebase Authentication, Cloud Firestore",
            "The app is installed and the user is on the Login screen.",
            ["User taps <i>Sign up</i>.", "User enters full name, email, password and confirmation.",
             "App validates every field (required, valid email, ≥ 6 characters, passwords match).",
             "App creates the account with <code>createUserWithEmailAndPassword()</code>.",
             "App saves the profile to <code>users/{uid}</code> and the session to SharedPreferences.",
             "App shows a welcome Toast and opens the Home screen."],
            "Invalid input: the field shows a red error and nothing is sent. Email already in use or no internet: "
            "a Toast explains the problem and the user stays on Sign Up.",
            "The user is logged in and sees an empty Expenses screen."),
    usecase("Login", "Registered user, Firebase Authentication",
            "The user has an account and is logged out.",
            ["User enters email and password.", "App validates the fields.",
             "App calls <code>signInWithEmailAndPassword()</code> and shows “Logging in…”.",
             "App reads the user's name from Firestore and saves the session.",
             "Home screen opens with “Hi &lt;name&gt; 👋”."],
            "Wrong password or unknown email: a Toast shows the reason and the button is enabled again. "
            "<i>Forgot password?</i> sends a reset email instead.",
            "The user is on the Home screen; next app start skips Login (auth-state check)."),
    usecase("Add Expense", "Logged-in user, Cloud Firestore",
            "The user is logged in and at least one group exists.",
            ["User taps <i>Add expense</i> (or taps a group card).",
             "User enters amount and title, picks group, payer, date and category.",
             "App shows the per-person share live as members are selected.",
             "App validates (amount &gt; 0, title, group, payer, at least one person).",
             "App saves the record to <code>expenses/{id}</code> and shows a Toast."],
            "Input is invalid: an error is shown and nothing is saved. No groups yet: a Toast asks the user to "
            "create a group first.",
            "The new expense appears at the top of the list and the totals and balances update."),
    usecase("View Expense Details", "Logged-in user, Cloud Firestore",
            "At least one expense exists.",
            ["User taps an expense card in the list.",
             "The Expense object is passed to the details screen through an Intent.",
             "The screen shows amount, share per person, group, payer, date, notes and the split list.",
             "A category banner image is loaded from the internet with Glide.",
             "In <code>onResume()</code> the record is re-read from Firestore."],
            "The record was deleted elsewhere: the screen closes automatically.",
            "The user sees all fields of the expense and can choose Edit or Delete."),
    usecase("Edit Expense", "Logged-in user, Cloud Firestore",
            "The user is on the details screen of an expense.",
            ["User taps <i>Edit</i>.", "The edit screen opens pre-filled with the existing values.",
             "User changes fields (e.g. who paid).", "App validates the input.",
             "App overwrites <code>expenses/{id}</code> with <code>set()</code> and shows “Expense updated”."],
            "Invalid input: an error is shown and the old data is kept.",
            "The details screen and list show the new values; balances are recalculated."),
    usecase("Delete Expense", "Logged-in user, Cloud Firestore",
            "The user is on the details or edit screen of an expense.",
            ["User taps <i>Delete</i>.", "An AlertDialog asks “Delete expense?” with the title and amount.",
             "User confirms.", "App deletes the document and shows “Expense deleted”."],
            "User taps <i>Cancel</i>: the dialog closes and nothing changes.",
            "The expense disappears from the list; totals and balances update instantly."),
    usecase("Settle Up", "Logged-in user, Cloud Firestore",
            "A group has unequal balances (someone owes money).",
            ["User opens the Balances tab and picks a group.",
             "App shows each member's net balance and the minimum payments needed.",
             "User taps <i>Mark paid</i> on one payment and confirms.",
             "App stores a “Settlement” record (payer = debtor, split = creditor)."],
            "User cancels: nothing is recorded. A settlement can later be undone from the Expenses list.",
            "Both members' balances move to zero for that debt; when all are zero the app shows "
            "“Everyone is settled up!”."),
]
for i in range(0, len(ucs), 2):
    head = "<h2>6.1 Use case descriptions" + (" (continued)" if i else "") + "</h2>"
    page(head + "".join(ucs[i:i + 2]))

# ------------------------------------------------------------------ 7. Architecture
pg = len(pages) + 1
page(h1("7", "Complete architecture diagram", pg) + """
<figure class="diagram"><img src="diagrams/architecture_diagram.png" alt="Architecture diagram">
<figcaption>Figure B — BillBuddy architecture: screens, adapters and logic, models, and data storage</figcaption></figure>
<h2>7.1 Explanation</h2>
<p><b>UI layer.</b> Eight Activities and four Fragments form the twelve screens. <code>SplashActivity</code> checks
<code>FirebaseAuth.getCurrentUser()</code> and opens either Login or Home. <code>HomeActivity</code> hosts a
BottomNavigationView and swaps the four Fragments with <code>FragmentManager.replace()</code>. Records move between
screens inside Intents (<code>putExtra</code> / <code>getSerializableExtra</code> / <code>getStringExtra</code>).</p>
<p><b>Adapters &amp; logic.</b> <code>ExpenseAdapter</code> and <code>GroupAdapter</code> (Adapter + ViewHolder)
bind model objects to CardView rows. <code>BalanceCalculator</code> is plain Java so it can be unit-tested;
<code>UiUtils</code> formats money, dates and avatars; Glide loads online images.</p>
""")

pg = len(pages) + 1
page("""
<p><b>Models.</b> <code>Expense</code> and <code>Group</code> implement <code>Serializable</code> so a whole record
can travel in an Intent; Firestore converts them automatically with <code>toObject()</code>. Computed helpers such
as <code>shareAmount()</code> are marked <code>@Exclude</code> so they are not saved.</p>
<p><b>Data &amp; services.</b> Firebase Authentication manages accounts. Cloud Firestore stores users, groups and
expenses; fragments listen with <code>addSnapshotListener()</code>, so every add, edit or delete appears on screen
immediately. Realtime Database stores feedback. SharedPreferences keeps the session and the currency setting.
Security rules make sure a user can only read and write documents whose <code>createdBy</code> equals their own uid.</p>
<h2>7.2 Database design</h2>
""" + table(["Collection / store", "Fields", "Used by"], [
    ("Firestore <code>users/{uid}</code>", "uid, name, email, createdAt", "Sign Up, Login, Profile"),
    ("Firestore <code>groups/{id}</code>", "id, name, members[ ], createdBy, createdAt", "Groups, Add Expense, Balances"),
    ("Firestore <code>expenses/{id}</code>", "id, groupId, groupName, title, amount, paidBy, splitAmong[ ], category, "
     "notes, date, createdBy, createdAt", "Expenses, Details, Add / Edit, Balances"),
    ("Realtime DB <code>/feedback/{pushId}</code>", "message, uid, email, createdAt", "Profile → Send feedback"),
    ("SharedPreferences <code>BillBuddyPrefs</code>", "isLoggedIn, userId, userName, userEmail", "Session"),
    ("SharedPreferences <code>BillBuddySettings</code>", "currencyIndex", "Currency (kept after logout)"),
]) + """
""")

page("""<h2>7.3 Lab coverage (Lab 1 – Lab 12)</h2>
<p>The table maps every lab of the Lab Manual to the place where it is used in BillBuddy.</p>
""" + table(["Lab", "Where it is used in BillBuddy"], [
    ("1 &amp; 2 Java", "Model classes with constructors/getters/setters (Expense, Group, User); ArrayList, "
                       "LinkedHashMap, HashMap; try-catch around Firestore / RTDB writes and number parsing."),
    ("3 First app", "XML layouts, TextView/EditText/Button, findViewById, setOnClickListener, Toasts."),
    ("4 ImageView, Intent, lifecycle, wave", "Local logo images and Glide online banners; back navigation; "
                                             "onResume() refresh on details; wave_bg on Login/Sign Up."),
    ("5 Splash, icon, SignUp/SignIn", "Animated splash, custom launcher icon, validated forms; email passed with "
                                      "putExtra / getStringExtra."),
    ("6 Bottom navigation", "BottomNavigationView with vector icons and 4 fragments via FragmentManager."),
    ("7 RecyclerView", "Expenses and groups lists (model, Adapter, ViewHolder, CardView, item clicks); ScrollView forms."),
    ("8 Intents + SharedPreferences", "Expense / Group passed through Intents; session and currency in SharedPreferences."),
    ("9 Realtime Database", "google-services.json, INTERNET permission; feedback stored in RTDB."),
    ("10 Firestore", "EditText data saved and read back; live updates with addSnapshotListener()."),
    ("11 Firebase Auth", "Register, login, reset password, logout, auth check on start, profile in Firestore."),
    ("12 Firestore CRUD", "Full CRUD on expenses and groups, AlertDialog before delete, search + category filter."),
]))

# ------------------------------------------------------------------ 8. Screenshots
shots = [
    ("01_splash.png", "Splash screen", "Animated logo on the gradient background; checks if a user is already logged in."),
    ("02_login.png", "Login", "Email and password with icons, password toggle, forgot-password link and wave UI."),
    ("02b_login_validation.png", "Login validation", "Submitting an empty form shows the error inside the field."),
    ("03_signup.png", "Sign Up", "Full name, email, password and confirmation, all validated before sending."),
    ("04_expenses_home.png", "Expenses (home)", "Greeting, monthly and all-time totals, search, category chips and the list."),
    ("05_expenses_filter.png", "Category filter", "Tapping the Rent chip shows only rent expenses."),
    ("06_expense_details.png", "Expense details", "Read screen with Glide banner, amount, per-person share, info and split."),
    ("07_add_expense.png", "Add expense", "Big amount field, group, payer, date picker, category chips and split chips."),
    ("08_edit_expense.png", "Edit expense", "Same form pre-filled with the saved record; the share updates live."),
    ("09_delete_confirm.png", "Delete confirmation", "AlertDialog asks before the record is deleted."),
    ("10_groups.png", "Groups", "Group cards with coloured initials, member count and an edit button."),
    ("11_add_group.png", "New group", "Group name and comma-separated members; duplicates are removed."),
    ("12_edit_group.png", "Edit group", "Rename or change members, or delete the group and its expenses."),
    ("13_balances.png", "Balances", "Group totals, each member's balance and the minimum settle-up payments."),
    ("14_settle_dialog.png", "Record payment", "Confirming “Mark paid” stores a settlement that can be undone."),
    ("15_profile.png", "Profile", "Avatar, display name, currency (PKR), feedback form and logout."),
]
per_page = 6
for i in range(0, len(shots), per_page):
    pg = len(pages) + 1
    head = h1("8", "Screenshots of the project", pg) if i == 0 else "<h2>Screenshots (continued)</h2>"
    intro = ("<p>Screenshots were taken from the running app on an Android emulator (Pixel, Android 14), in the "
             "order a user moves through the app, using a demo account with sample data.</p>") if i == 0 else ""
    cells = ""
    for j, (f, t, d) in enumerate(shots[i:i + per_page]):
        n = i + j + 1
        cells += (f'<figure class="shot"><img src="screenshots/{f}" alt="">'
                  f'<figcaption><b>Figure {n}: {E(t)}</b><br>{E(d)}</figcaption></figure>')
    page(head + intro + f'<div class="grid">{cells}</div>')

# ------------------------------------------------------------------ TOC page
toc_rows = "".join(
    f'<div class="toc-row"><span class="tn">{n}</span><span class="tt">{E(t)}</span>'
    f'<span class="dots"></span><span class="tp">{p}</span></div>' for n, t, p in toc)
pages[toc_index] = (f'<section class="page"><h1 class="plain">Table of contents</h1>{toc_rows}'
                    f'<p class="note">Page numbers are shown at the bottom of every page.</p></section>', True)

# ------------------------------------------------------------------ assemble
CSS = """
@page { size: A4; margin: 0; }
* { box-sizing: border-box; }
html, body { margin: 0; padding: 0; }
body { font-family: 'Segoe UI', Arial, sans-serif; color: #1F2937; font-size: 10.6pt; line-height: 1.5;
       -webkit-print-color-adjust: exact; print-color-adjust: exact; background: #e5e7eb; }
.page { width: 210mm; height: 297mm; padding: 18mm 18mm 20mm; position: relative; overflow: hidden;
        background: white; break-after: page; margin: 0 auto; }
.page .footer { position: absolute; bottom: 9mm; left: 18mm; right: 18mm; display: flex; justify-content: space-between;
        font-size: 8.5pt; color: #6B7280; border-top: 1px solid #E5E7EB; padding-top: 2mm; }
h1 { font-size: 19pt; color: #3730A3; margin: 0 0 4mm; display: flex; align-items: center; gap: 3mm; }
h1 + * { margin-top: 0; }
h1 .num { background: linear-gradient(135deg, #4F46E5, #8B5CF6); color: white; border-radius: 3mm;
          font-size: 13pt; padding: 1mm 3mm; }
h1.plain { margin-bottom: 8mm; }
h2 { font-size: 12.5pt; color: #4F46E5; margin: 5mm 0 2mm; }
p { margin: 0 0 2.6mm; text-align: justify; }
ul, ol { margin: 0 0 3mm; padding-left: 6mm; } li { margin-bottom: 1mm; }
code { font-family: Consolas, monospace; font-size: 9pt; background: #EEF2FF; color: #3730A3; padding: 0 1mm; border-radius: 1mm; }
table { width: 100%; border-collapse: collapse; margin: 2mm 0 4mm; font-size: 9.6pt; }
th, td { border: 1px solid #E5E7EB; padding: 1.6mm 2.4mm; vertical-align: top; text-align: left; }
thead th { background: #4F46E5; color: white; }
tbody tr:nth-child(even) td { background: #F9FAFB; }
table.small { font-size: 8.8pt; } table.small td { padding: 1.2mm 2mm; }
table.uc { margin-bottom: 5mm; font-size: 9.2pt; }
table.uc th { width: 34mm; background: #EEF2FF; color: #3730A3; }
table.uc ol { margin: 0; padding-left: 5mm; } table.uc li { margin: 0; }
.aim { background: #EEF2FF; border-left: 2mm solid #4F46E5; padding: 5mm 6mm; font-size: 12pt; color: #1E1B4B;
       border-radius: 2mm; margin: 2mm 0 9mm; line-height: 1.6; }
ol.obj li { margin-bottom: 3mm; }
.cols { display: grid; grid-template-columns: 1fr 1fr; gap: 6mm; } .cols h2 { margin-top: 0; }
figure { margin: 0; }
figure.diagram img { width: 100%; border: 1px solid #E5E7EB; border-radius: 2mm; }
figcaption { font-size: 9pt; color: #6B7280; text-align: center; margin-top: 1.5mm; }
.grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 5mm 6mm; }
figure.shot img { width: 100%; height: 88mm; object-fit: contain; border: 1px solid #D1D5DB; border-radius: 3mm; background:#F3F4F6; }
figure.shot figcaption { text-align: left; font-size: 8.4pt; color: #374151; line-height: 1.35; }
.toc-row { display: flex; align-items: baseline; font-size: 12pt; margin-bottom: 4mm; }
.toc-row .tn { width: 10mm; font-weight: bold; color: #4F46E5; } .toc-row .dots { flex: 1; border-bottom: 1px dotted #9CA3AF; margin: 0 2mm; }
.toc-row .tp { font-weight: bold; }
.note { color: #6B7280; font-size: 9pt; margin-top: 10mm; }
/* cover */
.cover { background: linear-gradient(160deg, #4F46E5 0%, #8B5CF6 62%, #ffffff 62.1%); }
.title { text-align: center; color: white; }
.title .uni { font-size: 20pt; font-weight: bold; margin-top: 4mm; }
.title .dept { font-size: 10pt; opacity: .85; }
.title .logo { width: 34mm; height: 34mm; margin: 12mm auto 4mm; border-radius: 8mm; background: rgba(255,255,255,.18);
               display: flex; align-items: center; justify-content: center; }
.title .logo img { display: none; } .title .logo img.glyph { display: block; width: 18mm; }
.title .app { font-size: 34pt; font-weight: bold; letter-spacing: .5pt; }
.title .tag { font-size: 12pt; opacity: .9; }
.title .kind { display: inline-block; margin-top: 6mm; padding: 1.5mm 6mm; border: 1px solid rgba(255,255,255,.6);
               border-radius: 10mm; font-size: 10.5pt; }
.title table { color: #1F2937; background: white; width: 150mm; margin: 0 auto; }
.title table.meta { margin-top: 30mm; font-size: 10.5pt; }
.title table.meta th { width: 42mm; background: #EEF2FF; color: #3730A3; }
.title table.meta td.link { color: #4F46E5; font-weight: bold; word-break: break-all; }
.title table.team { margin-top: 5mm; font-size: 10.5pt; }
"""

JS = """
// Marks pages whose content overflows so the build script can detect it.
window.addEventListener('load', () => {
  const bad = [];
  document.querySelectorAll('.page').forEach((p, i) => {
    const limit = p.getBoundingClientRect().bottom - 20 * 3.78; // keep clear of the footer
    let maxBottom = 0;
    p.querySelectorAll(':scope > *:not(.footer)').forEach(el => { maxBottom = Math.max(maxBottom, el.getBoundingClientRect().bottom); });
    if (maxBottom > limit) bad.push(i + 1);
  });
  document.body.setAttribute('data-overflow', bad.join(',') || 'none');
});
"""

total = len(pages)
out = []
for i, (h, footer) in enumerate(pages, start=1):
    if footer:
        h = h.replace("</section>",
                      f'<div class="footer"><span>{APP} — {COURSE} · {SECTION}</span><span>Page {i} of {total}</span></div></section>')
    out.append(h)

doc = (f'<!doctype html><html lang="en"><head><meta charset="utf-8"><title>{APP} — Project Document</title>'
       f'<style>{CSS}</style><script>{JS}</script></head><body>{"".join(out)}</body></html>')
with open(os.path.join(HERE, "BillBuddy_Document.html"), "w", encoding="utf-8") as f:
    f.write(doc)
print(f"wrote BillBuddy_Document.html ({total} pages)")
for n, t, p in toc:
    print(f"  {n:>2} {t:<35} p.{p}")
