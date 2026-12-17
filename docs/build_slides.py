"""Builds the BillBuddy presentation (.pptx) with python-pptx.

The same slide description is also rendered to HTML (identical coordinates) so the layout
can be checked in a browser:  python docs/build_slides.py  ->  docs/<deck>.pptx + docs/slides_preview.html
Edit SECTION / INSTRUCTOR / GITHUB below, then rebuild.
"""
import html as H
import os

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.oxml.ns import qn
from pptx.util import Emu, Inches, Pt

HERE = os.path.dirname(os.path.abspath(__file__))
A = lambda *p: os.path.join(HERE, *p)

SECTION = "[Section]"
INSTRUCTOR = "[Instructor Name]"
GITHUB = "github.com/Farhan-Somro/CS02310-BillBuddy"
TEAM = [("Farhan Javed", "70144772"), ("Taha Akbar", "70150268")]
OUT = A(f"CS02310_MAD_Section_BillBuddy_Slides.pptx")

# Palette taken from the app's own theme
INK, INDIGO, VIOLET, SOFT, GREY, WHITE = "1E1B4B", "4F46E5", "8B5CF6", "EEF2FF", "6B7280", "FFFFFF"
GREEN, PINK, AMBER, SKY, LINE = "10B981", "EC4899", "F59E0B", "0EA5E9", "E5E7EB"
FONT = "Calibri"
W, HH = 13.333, 7.5

slides = []


# ------------------------------------------------------------------ tiny slide DSL
class Slide:
    def __init__(self, dark=False, notes=""):
        self.dark, self.notes, self.els = dark, notes, []
        slides.append(self)

    def rect(self, x, y, w, h, fill, r=0.16, line=None):
        self.els.append(("rect", x, y, w, h, fill, r, line)); return self

    def circle(self, x, y, d, fill):
        self.els.append(("circle", x, y, d, fill)); return self

    def img(self, path, x, y, w, h):
        self.els.append(("img", path, x, y, w, h)); return self

    def text(self, x, y, w, h, paras, size=16, color=INK, bold=False, align="l", valign="t", font=FONT):
        """paras: str | list of str | list of dict(runs=[(text, opts)], bullet, align, after)"""
        if isinstance(paras, str):
            paras = [paras]
        norm = []
        for p in paras:
            if isinstance(p, str):
                p = {"runs": [(p, {})]}
            norm.append(p)
        self.els.append(("text", x, y, w, h, norm, dict(size=size, color=color, bold=bold, align=align,
                                                       valign=valign, font=font)))
        return self


def P(*runs, bullet=False, after=6, align=None, size=None):
    rr = []
    for r in runs:
        rr.append((r, {}) if isinstance(r, str) else r)
    d = {"runs": rr, "bullet": bullet, "after": after}
    if align: d["align"] = align
    if size: d["size"] = size
    return d


def B(t, **o):  # bold run
    o["bold"] = True
    return (t, o)


def C(t, color, **o):
    o["color"] = color
    return (t, o)


def header(s, num, title, kicker):
    s.text(0.6, 0.38, 8, 0.32, f"{num:02d}  ·  {kicker.upper()}", size=12, color=VIOLET, bold=True)
    s.text(0.6, 0.66, 12.1, 0.75, title, size=34, bold=True, color=INK)


def footer(s, n):
    s.text(0.6, 7.02, 6, 0.3, "BillBuddy  ·  CS02310 Mobile Application Development", size=10, color=GREY)
    s.text(11.73, 7.02, 1, 0.3, str(n), size=10, color=GREY, align="r")


def card(s, x, y, w, h, fill=SOFT):
    s.rect(x, y, w, h, fill, r=0.12)


def icon(s, x, y, emoji, fill, d=0.62):
    s.circle(x, y, d, fill)
    s.text(x, y, d, d, emoji, size=int(d * 30), align="c", valign="m", font="Segoe UI Emoji")


def phone(s, name, x, y, h):
    w = h * 400 / 880
    s.img(A("slides_assets", f"phone_{name}.png"), x, y, w, h)
    return w


# ------------------------------------------------------------------ slides
n = 0

# 1 Title
n += 1
s = Slide(dark=True, notes="Presenter: Farhan. Introduce the team and the app in one sentence: BillBuddy helps "
          "roommates record shared bills and tells them who owes whom.")
s.img(A("slides_assets", "bg_dark.png"), 0, 0, W, HH)
s.rect(0.7, 0.75, 0.95, 0.95, "6D62F0", r=0.28)
s.img(A("diagrams", "logo_white.png"), 0.92, 0.97, 0.51, 0.51)
s.text(0.7, 1.95, 7.2, 1.1, "BillBuddy", size=60, bold=True, color=WHITE)
s.text(0.7, 3.0, 7.2, 0.5, "Smart roommate expense splitter for Android", size=22, color="C7D2FE")
s.text(0.7, 3.75, 7.0, 1.9, [
    P(B("Course: "), "Mobile Application Development (CS02310)  ·  Section " + SECTION, after=4),
    P(B("Instructor: "), INSTRUCTOR, after=4),
    P(B("Team: "), f"{TEAM[0][0]} ({TEAM[0][1]})  ·  {TEAM[1][0]} ({TEAM[1][1]})", after=4),
    P(B("GitHub: "), GITHUB, after=4),
], size=15, color=WHITE)
s.text(0.7, 6.55, 7, 0.4, "The University of Lahore  ·  Department of Software Engineering  ·  Fall 2026",
       size=12, color="A5B4FC")
phone(s, "04_expenses_home", 8.05, 0.55, 6.4)
phone(s, "13_balances", 10.05, 0.95, 6.0)

# 2 Outline
n += 1
s = Slide(notes="Presenter: Farhan. Walk through the agenda; Farhan covers 1–10, Taha covers 11–20 and the demo.")
header(s, n, "What we will cover", "Outline")
items = ["Introduction", "Aim of the project", "Objectives", "Scope", "Use case diagram", "Use case descriptions",
         "Architecture", "Tools & technologies", "Lab coverage (Lab 1–12)", "Database design", "CRUD operations",
         "Screenshots", "GitHub repository", "Challenges & learning", "Conclusion, demo & Q&A"]
for i, t in enumerate(items):
    col, row = divmod(i, 5)
    x, y = 0.6 + col * 4.1, 1.75 + row * 0.98
    card(s, x, y, 3.8, 0.78, SOFT)
    s.circle(x + 0.17, y + 0.14, 0.5, INDIGO)
    s.text(x + 0.17, y + 0.14, 0.5, 0.5, str(i + 1), size=15, bold=True, color=WHITE, align="c", valign="m")
    s.text(x + 0.85, y + 0.14, 2.85, 0.5, t, size=16, bold=True, valign="m")
footer(s, n)

# 3 Introduction
n += 1
s = Slide(notes="Presenter: Farhan. Tell the story: four roommates, one pays rent, one pays electricity — after "
          "a month nobody knows who owes whom.")
header(s, n, "Shared bills become arguments", "Introduction")
s.text(0.6, 1.65, 7.4, 1.6, [
    P("Roommates, hostel students and friends on trips pay for each other every day. The record lives in a "
      "WhatsApp chat or on paper, and at the end of the month ", B("nobody is sure who owes whom."), after=8),
    P("Working out the fewest payments to settle everyone is also hard to do by hand."),
], size=17, color="374151")
users = [("🏠", "Roommates", "Rent, utilities, groceries, internet", INDIGO),
         ("🎓", "Hostel students", "Mess bills and daily food", VIOLET),
         ("✈️", "Friends on trips", "Hotel, fuel and meals", PINK)]
for i, (e, t, d, c) in enumerate(users):
    y = 3.55 + i * 1.08
    card(s, 0.6, y, 7.4, 0.9, "F9FAFB")
    icon(s, 0.78, y + 0.14, e, c)
    s.text(1.6, y + 0.1, 6.2, 0.38, t, size=17, bold=True)
    s.text(1.6, y + 0.47, 6.2, 0.35, d, size=14, color=GREY)
phone(s, "01_splash", 8.7, 1.45, 5.3)
phone(s, "02_login", 10.9, 1.45, 5.3)
footer(s, n)

# 4 Aim
n += 1
s = Slide(notes="Presenter: Farhan. Read the aim slowly; it is the one sentence the whole app is built around.")
header(s, n, "Aim of the project", "Aim")
card(s, 0.6, 1.8, 12.1, 3.0, SOFT)
s.text(1.1, 2.05, 11.1, 2.5,
       "To develop a native Android app that lets roommates and friends record shared expenses in one place, "
       "automatically calculates how much each person owes, and suggests the fewest payments needed to settle "
       "all debts — with data stored securely in the cloud.", size=26, color=INK, valign="m")
stats = [("12", "screens"), ("4", "CRUD operations"), ("3", "Firebase services"), ("12/12", "labs covered")]
for i, (v, l) in enumerate(stats):
    x = 0.6 + i * 3.1
    s.text(x, 5.15, 2.9, 0.9, v, size=48, bold=True, color=INDIGO)
    s.text(x, 6.05, 2.9, 0.4, l, size=15, color=GREY)
footer(s, n)

# 5 Objectives
n += 1
s = Slide(notes="Presenter: Farhan. Each objective starts with an action verb and maps to a feature we will demo.")
header(s, n, "Objectives", "Objectives")
objs = [("Develop", "secure sign up, login, reset and logout with Firebase Auth"),
        ("Implement", "full CRUD for expenses and groups on Firestore"),
        ("Display", "live expense lists in RecyclerView + CardView"),
        ("Provide", "search by text and filter by category"),
        ("Calculate", "net balances and a minimum-payment settle-up plan"),
        ("Store", "session and currency in SharedPreferences, feedback in RTDB"),
        ("Design", "a consistent Material 3 UI with dark mode"),
        ("Protect", "data with owner-only security rules")]
for i, (v, d) in enumerate(objs):
    col, row = divmod(i, 4)
    x, y = 0.6 + col * 6.15, 1.7 + row * 1.25
    card(s, x, y, 5.95, 1.05, "F9FAFB")
    s.circle(x + 0.2, y + 0.24, 0.56, VIOLET if col else INDIGO)
    s.text(x + 0.2, y + 0.24, 0.56, 0.56, str(i + 1), size=16, bold=True, color=WHITE, align="c", valign="m")
    s.text(x + 0.95, y + 0.12, 4.85, 0.82, [P(B(v, color=INDIGO), " " + d, after=0)], size=16, valign="m")
footer(s, n)

# 6 Scope
n += 1
s = Slide(notes="Presenter: Farhan. Be honest about what is out of scope — the examiners like clear boundaries.")
header(s, n, "Scope of the project", "Scope")
card(s, 0.6, 1.7, 5.9, 4.55, "ECFDF5")
s.text(0.9, 1.88, 5.3, 0.45, "✅  In scope", size=20, bold=True, color="047857", font="Segoe UI Emoji")
s.text(0.9, 2.45, 5.4, 3.7, [P(t, bullet=True, after=5) for t in [
    "Email/password accounts", "Groups: create, edit, delete", "Expenses: add, view, edit, delete",
    "Equal split between chosen members", "Search, category filter, totals",
    "Balances + minimum settle-up plan", "Profile, currency (PKR), feedback", "Light and dark theme"]],
    size=16, color="1F2937")
card(s, 6.8, 1.7, 5.9, 4.55, "FEF2F2")
s.text(7.1, 1.88, 5.3, 0.45, "⛔  Out of scope", size=20, bold=True, color="B91C1C", font="Segoe UI Emoji")
s.text(7.1, 2.45, 5.4, 3.7, [P(t, bullet=True, after=5) for t in [
    "Real money transfers (JazzCash, bank)", "Unequal / percentage splits",
    "One group shared live across accounts", "Receipt photos and OCR",
    "Push notifications", "iOS and web versions"]], size=16, color="1F2937")
s.text(0.6, 6.4, 12.1, 0.45, [P(B("Platform: "), "Android 7.0+ (min SDK 24, target 34)  ·  ", B("Database: "),
                                 "Cloud Firestore + Realtime Database  ·  ", B("Users: "), "roommates in Pakistan")],
       size=14, color=GREY)
footer(s, n)

# 7 Use case diagram
n += 1
s = Slide(notes="Presenter: Farhan. One human actor (User) and three Firebase system actors. Right column writes "
          "data; left column reads it live.")
header(s, n, "Use case diagram", "Use cases")
s.img(A("diagrams", "use_case_diagram.png"), 0.6, 1.5, 7.7, 5.5)
s.text(8.9, 1.8, 3.8, 4.8, [
    P(B("Actors"), after=4), P("User (roommate)", bullet=True, after=2), P("Firebase Auth", bullet=True, after=2),
    P("Cloud Firestore", bullet=True, after=2), P("Realtime Database", bullet=True, after=10),
    P(B("16 use cases"), after=4), P("«extend» for search and undo settlement", after=0)], size=14, color="374151")
footer(s, n)

# 8 Use case descriptions
n += 1
s = Slide(notes="Presenter: Farhan. Explain the main flow and the alternate flow for each; the document has all seven.")
header(s, n, "Key use cases", "Use case descriptions")
ucs = [("Register", INDIGO, "New user", ["Enter name, email, password", "App validates every field",
                                        "Firebase creates the account", "Profile saved to Firestore"],
        "Invalid input → red field error, nothing sent", "User lands on the Home screen"),
       ("Add expense", VIOLET, "Logged-in user", ["Tap Add expense", "Fill amount, title, payer, split",
                                                  "App validates input", "Saved to Firestore + Toast"],
        "No group yet → Toast asks to create one", "Expense appears in the list"),
       ("Delete expense", PINK, "Logged-in user", ["Open details, tap Delete", "AlertDialog asks to confirm",
                                                   "Document deleted + Toast", "Balances recalculate"],
        "Cancel → nothing changes", "Totals and balances update live")]
for i, (t, c, actor, flow, alt, res) in enumerate(ucs):
    x = 0.6 + i * 4.1
    card(s, x, 1.7, 3.85, 5.0, "F9FAFB")
    s.rect(x, 1.7, 3.85, 0.75, c, r=0.12)
    s.text(x + 0.25, 1.7, 3.4, 0.75, t, size=20, bold=True, color=WHITE, valign="m")
    s.text(x + 0.25, 2.6, 3.4, 0.35, [P(B("Actor: "), actor, after=0)], size=14, color=GREY)
    s.text(x + 0.25, 3.05, 3.45, 2.3, [P(f"{k + 1}. {f}", after=5) for k, f in enumerate(flow)], size=15)
    s.text(x + 0.25, 4.6, 3.45, 0.95, [P(B("Alternate: "), alt, after=0)], size=14, color="374151")
    s.text(x + 0.25, 5.6, 3.45, 0.9, [P(B("Result: "), res, after=0)], size=14, color="374151")
footer(s, n)

# 9 Architecture
n += 1
s = Slide(notes="Presenter: Farhan. Go top to bottom: screens → adapters & logic → models → Firebase and "
          "SharedPreferences.")
header(s, n, "Architecture", "Architecture diagram")
s.img(A("diagrams", "architecture_diagram.png"), 0.6, 1.55, 7.6, 5.37)
layers = [("UI", "8 Activities + 4 Fragments, Intents between screens", INDIGO),
          ("Adapters & logic", "ExpenseAdapter, GroupAdapter, BalanceCalculator, Glide", VIOLET),
          ("Models", "Expense, Group, User — Serializable POJOs", SKY),
          ("Data", "Firebase Auth, Firestore, Realtime DB, SharedPreferences", GREEN)]
for i, (t, d, c) in enumerate(layers):
    y = 1.65 + i * 1.3
    s.circle(8.55, y + 0.12, 0.42, c)
    s.text(9.15, y, 3.6, 0.4, t, size=17, bold=True)
    s.text(9.15, y + 0.4, 3.6, 0.8, d, size=14, color=GREY)
footer(s, n)

# 10 Tools
n += 1
s = Slide(notes="Presenter: Farhan. Mention that everything runs on Firebase's free Spark plan.")
header(s, n, "Tools & technologies", "Tools")
tools = [("🛠️", "Android Studio", "IDE, emulator, Gradle build", INDIGO),
         ("☕", "Java 11", "All app code, OOP models", AMBER),
         ("🎨", "Material 3 + XML", "Layouts, theme, dark mode", VIOLET),
         ("🔐", "Firebase Auth", "Email & password accounts", "F97316"),
         ("🗂️", "Cloud Firestore", "Users, groups, expenses", GREEN),
         ("⚡", "Realtime Database", "Feedback log", PINK),
         ("🖼️", "Glide 4.16", "Online images", SKY),
         ("🐙", "Git & GitHub", "Version control, README", INK)]
for i, (e, t, d, c) in enumerate(tools):
    col, row = i % 4, i // 4
    x, y = 0.6 + col * 3.07, 1.75 + row * 2.45
    card(s, x, y, 2.85, 2.2, "F9FAFB")
    icon(s, x + 0.25, y + 0.25, e, c, d=0.75)
    s.text(x + 0.25, y + 1.15, 2.45, 0.42, t, size=18, bold=True)
    s.text(x + 0.25, y + 1.58, 2.45, 0.5, d, size=14, color=GREY)
footer(s, n)

# 11 Lab coverage
n += 1
s = Slide(notes="Presenter: Taha. Every lab from the manual is used somewhere in the app; point to the screen for each.")
header(s, n, "Lab coverage — Lab 1 to Lab 12", "Lab coverage")
labs = [("1–2", "Java OOP", "Expense/Group/User models, ArrayList, HashMap, try-catch"),
        ("3", "First app", "XML layouts, findViewById, click listeners, Toasts"),
        ("4", "Image, Intent, lifecycle", "Local + Glide images, onResume refresh, wave UI"),
        ("5", "Splash & sign in", "Animated splash, launcher icon, putExtra(\"email\")"),
        ("6", "Bottom navigation", "4 fragments via FragmentManager"),
        ("7", "RecyclerView", "Adapter + ViewHolder, CardView items, ScrollView"),
        ("8", "Intents & prefs", "Expense passed by Intent, session in SharedPreferences"),
        ("9", "Realtime Database", "Feedback stored under /feedback"),
        ("10", "Firestore", "Saved from EditTexts, addSnapshotListener()"),
        ("11", "Firebase Auth", "Register, login, auth check, logout"),
        ("12", "Firestore CRUD", "Full CRUD, delete dialog, search + filter")]
for i, (l, t, d) in enumerate(labs):
    col, row = divmod(i, 6)
    x, y = 0.6 + col * 6.15, 1.6 + row * 0.88
    card(s, x, y, 5.95, 0.76, "F9FAFB")
    s.rect(x + 0.12, y + 0.13, 0.9, 0.5, INDIGO if col == 0 else VIOLET, r=0.25)
    s.text(x + 0.12, y + 0.13, 0.9, 0.5, l, size=14, bold=True, color=WHITE, align="c", valign="m")
    s.text(x + 1.2, y + 0.06, 4.65, 0.34, t, size=15, bold=True)
    s.text(x + 1.2, y + 0.38, 4.65, 0.34, d, size=12, color=GREY)
footer(s, n)

# 12 Database design
n += 1
s = Slide(notes="Presenter: Taha. Firestore stores documents, not tables; every document carries createdBy so the "
          "security rules can check ownership.")
header(s, n, "Database design", "Database design")
cols = [("users/{uid}", "Firestore", GREEN, ["uid", "name", "email", "createdAt"]),
        ("groups/{id}", "Firestore", GREEN, ["id", "name", "members [ ]", "createdBy", "createdAt"]),
        ("expenses/{id}", "Firestore", GREEN, ["id · groupId · groupName", "title · amount · category",
                                                "paidBy · splitAmong [ ]", "notes · date", "createdBy · createdAt"]),
        ("/feedback/{pushId}", "Realtime DB", PINK, ["message", "uid", "email", "createdAt"])]
for i, (t, kind, c, fields) in enumerate(cols):
    x = 0.6 + i * 3.07
    card(s, x, 1.7, 2.85, 3.85, "F9FAFB")
    s.text(x + 0.22, 1.85, 2.5, 0.3, kind.upper(), size=11, bold=True, color=c)
    s.text(x + 0.22, 2.15, 2.5, 0.45, t, size=17, bold=True, font="Consolas")
    s.text(x + 0.22, 2.75, 2.5, 2.7, [P(f, bullet=True, after=4) for f in fields], size=14, color="374151")
card(s, 0.6, 5.75, 12.1, 0.95, SOFT)
s.text(0.9, 5.75, 11.6, 0.95, [P(B("SharedPreferences: "), "BillBuddyPrefs (isLoggedIn, userId, userName, userEmail)  ·  "
                                 "BillBuddySettings (currencyIndex — PKR by default, kept after logout)", after=0)],
       size=15, valign="m")
footer(s, n)

# 13 CRUD
n += 1
s = Slide(notes="Presenter: Taha. Show the Firestore call behind each operation; every one ends with a Toast.")
header(s, n, "CRUD operations on expenses", "CRUD")
crud = [("C", "Create", "Add expense form validates input, then", "document(id).set(expense)", INDIGO),
        ("R", "Read", "List listens live; tap opens details via Intent", "addSnapshotListener()", SKY),
        ("U", "Update", "Edit screen opens pre-filled, saves with", "document(id).set(updated)", VIOLET),
        ("D", "Delete", "AlertDialog confirms, then", "document(id).delete()", PINK)]
for i, (l, t, d, code, c) in enumerate(crud):
    x = 0.6 + i * 3.07
    card(s, x, 1.7, 2.85, 4.1, "F9FAFB")
    s.circle(x + 0.25, 1.95, 0.9, c)
    s.text(x + 0.25, 1.95, 0.9, 0.9, l, size=32, bold=True, color=WHITE, align="c", valign="m")
    s.text(x + 0.25, 3.05, 2.45, 0.45, t, size=22, bold=True)
    s.text(x + 0.25, 3.55, 2.45, 1.1, d, size=14, color="374151")
    s.rect(x + 0.2, 4.75, 2.45, 0.7, "1E1B4B", r=0.1)
    s.text(x + 0.3, 4.75, 2.3, 0.7, code, size=11, color="C7D2FE", valign="m", font="Consolas")
s.text(0.6, 6.05, 12.1, 0.7, [P("Groups use the same pattern. Deleting a group removes its expenses in one ",
                                 B("WriteBatch"), ", and data stays after the app restarts because it lives in Firestore.",
                                 after=0)], size=15, color=GREY)
footer(s, n)

# 14–17 Screenshots
shot_slides = [
    ("Splash & login", "Screenshots 1/4", [("01_splash", "Animated splash"), ("02_login", "Login + wave UI"),
                                           ("02b_login_validation", "Validation error"), ("03_signup", "Sign up")]),
    ("Home & navigation", "Screenshots 2/4", [("04_expenses_home", "Expenses home"), ("10_groups", "Groups tab"),
                                              ("13_balances", "Balances tab"), ("15_profile", "Profile tab")]),
    ("List & details", "Screenshots 3/4", [("05_expenses_filter", "Category filter"),
                                           ("06_expense_details", "Expense details"),
                                           ("12_edit_group", "Edit group"), ("14_settle_dialog", "Mark paid")]),
    ("Add, edit & delete", "Screenshots 4/4", [("07_add_expense", "Add expense"), ("08_edit_expense", "Edit expense"),
                                               ("09_delete_confirm", "Delete confirmation"),
                                               ("11_add_group", "New group")]),
]
for title, kick, shots in shot_slides:
    n += 1
    s = Slide(notes="Presenter: Taha. Describe each screen in one line, then switch to the live demo if time allows.")
    header(s, n, title, kick)
    for i, (f, cap) in enumerate(shots):
        x = 0.85 + i * 3.1
        phone(s, f, x, 1.55, 4.95)
        s.text(x - 0.1, 6.55, 2.45, 0.4, cap, size=15, bold=True, align="c")
    footer(s, n)

# 18 GitHub
n += 1
s = Slide(notes="Presenter: Taha. Open the repository and show the README and the commit history from both members.")
header(s, n, "GitHub repository", "GitHub")
card(s, 0.6, 1.7, 7.0, 1.2, "1E1B4B")
s.text(0.9, 1.7, 6.5, 1.2, [P(C("Repository", "A5B4FC", size=13), after=2), P(B(GITHUB, color=WHITE), after=0)],
       size=18, valign="m")
s.text(0.6, 3.15, 7.0, 3.6, [P(B("README.md includes"), after=6)] + [P(t, bullet=True, after=4) for t in [
    "App description and team members with SAP IDs", "Features and Lab 1–12 coverage list",
    "Tools, Firebase setup and database used", "Screenshots of the main screens", "Steps to build and run",
    ".gitignore keeps build/, .gradle/ and local.properties out"]], size=16, color="374151")
for i, (name, sap) in enumerate(TEAM):
    y = 1.7 + i * 2.55
    card(s, 8.0, y, 4.7, 2.3, "F9FAFB")
    icon(s, 8.25, y + 0.25, "👤", INDIGO if i == 0 else VIOLET, d=0.7)
    s.text(9.15, y + 0.25, 3.4, 0.4, name, size=19, bold=True)
    s.text(9.15, y + 0.65, 3.4, 0.35, f"SAP ID {sap}", size=14, color=GREY)
    s.text(8.25, y + 1.15, 4.25, 1.0, "Contribution: [add this member's main screens / features]",
           size=14, color="374151")
footer(s, n)

# 19 Challenges
n += 1
s = Slide(notes="Presenter: Taha. These are real problems we hit while building the app.")
header(s, n, "Challenges & what we learned", "Challenges and learning")
ch = [("🔑", "Fake Firebase config", "The starter google-services.json was a placeholder, so login never "
       "really worked. We created a real Firebase project and removed the fake-login fallback.", AMBER),
      ("🛡️", "Security rules vs queries", "Owner-only rules rejected unfiltered queries. Every query now filters "
       "by createdBy = current uid.", GREEN),
      ("➗", "Rounding in settle-up", "Splitting Rs 10 three ways left 1 paisa unsettled. Keeping exact "
       "amounts and rounding only on screen fixed it — checked with JUnit tests.", INDIGO),
      ("📅", "Dates shifting by a day", "The date picker returns UTC midnight; formatting in local time showed "
       "the wrong day in some zones. All dates are now formatted in UTC.", PINK)]
for i, (e, t, d, c) in enumerate(ch):
    col, row = i % 2, i // 2
    x, y = 0.6 + col * 6.15, 1.75 + row * 2.4
    card(s, x, y, 5.95, 2.1, "F9FAFB")
    icon(s, x + 0.25, y + 0.28, e, c, d=0.7)
    s.text(x + 1.15, y + 0.28, 4.6, 0.45, t, size=19, bold=True)
    s.text(x + 1.15, y + 0.8, 4.6, 1.2, d, size=14, color="374151")
footer(s, n)

# 20 Conclusion
n += 1
s = Slide(dark=True, notes="Presenter: Taha. Summarise, list future work, then start the live demo and take questions.")
s.img(A("slides_assets", "bg_dark.png"), 0, 0, W, HH)
s.text(0.7, 0.6, 8, 0.35, f"{n:02d}  ·  CONCLUSION", size=12, bold=True, color="A5B4FC")
s.text(0.7, 0.95, 7.6, 1.0, "Thank you — questions?", size=44, bold=True, color=WHITE)
s.text(0.7, 2.15, 7.4, 1.7, [
    P("BillBuddy turns a messy WhatsApp thread into a clear list of who paid, who owes and the fewest payments to "
      "settle — with full CRUD, live sync and secure Firebase storage.", after=0)], size=17, color="E0E7FF")
s.text(0.7, 3.95, 7.4, 0.45, "Future improvements", size=20, bold=True, color=WHITE)
s.text(0.7, 4.45, 7.4, 2.2, [P(t, bullet=True, after=5) for t in [
    "Shared groups with invite codes, synced across members' phones",
    "Unequal splits (percent or exact amounts)",
    "Receipt photos and payment reminders (notifications)",
    "JazzCash / Easypaisa payment links"]], size=16, color="E0E7FF")
s.text(0.7, 6.75, 8, 0.4, f"{TEAM[0][0]} ({TEAM[0][1]})  ·  {TEAM[1][0]} ({TEAM[1][1]})  ·  {GITHUB}",
       size=12, color="A5B4FC")
phone(s, "06_expense_details", 9.2, 0.75, 6.0)


# ------------------------------------------------------------------ pptx backend
def rgb(h):
    return RGBColor.from_string(h)


def build_pptx():
    prs = Presentation()
    prs.slide_width, prs.slide_height = Inches(W), Inches(HH)
    blank = prs.slide_layouts[6]
    for sl in slides:
        slide = prs.slides.add_slide(blank)
        slide.background.fill.solid()
        slide.background.fill.fore_color.rgb = rgb(INK if sl.dark else WHITE)
        for el in sl.els:
            kind = el[0]
            if kind in ("rect", "circle"):
                if kind == "rect":
                    _, x, y, w, h, fill, r, line = el
                    shp = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE if r else MSO_SHAPE.RECTANGLE,
                                                 Inches(x), Inches(y), Inches(w), Inches(h))
                    if r:
                        shp.adjustments[0] = min(0.5, r / min(w, h))
                else:
                    _, x, y, d, fill = el
                    shp = slide.shapes.add_shape(MSO_SHAPE.OVAL, Inches(x), Inches(y), Inches(d), Inches(d))
                    line = None
                shp.fill.solid()
                shp.fill.fore_color.rgb = rgb(fill)
                if line:
                    shp.line.color.rgb = rgb(line)
                else:
                    shp.line.fill.background()
                shp.shadow.inherit = False
            elif kind == "img":
                _, path, x, y, w, h = el
                slide.shapes.add_picture(path, Inches(x), Inches(y), Inches(w), Inches(h))
            elif kind == "text":
                _, x, y, w, h, paras, o = el
                tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
                tf = tb.text_frame
                tf.word_wrap = True
                tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
                tf.vertical_anchor = {"t": MSO_ANCHOR.TOP, "m": MSO_ANCHOR.MIDDLE, "b": MSO_ANCHOR.BOTTOM}[o["valign"]]
                for i, p in enumerate(paras):
                    para = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
                    para.alignment = {"l": PP_ALIGN.LEFT, "c": PP_ALIGN.CENTER, "r": PP_ALIGN.RIGHT}[p.get("align", o["align"])]
                    para.space_after = Pt(p.get("after", 6))
                    if p.get("bullet"):
                        pPr = para._p.get_or_add_pPr()
                        pPr.set("marL", str(Emu(Inches(0.28))))
                        pPr.set("indent", str(-Emu(Inches(0.28))))
                        bu = pPr.makeelement(qn("a:buChar"), {"char": "•"})
                        pPr.append(bu)
                    for t, ro in p["runs"]:
                        run = para.add_run()
                        run.text = t
                        f = run.font
                        f.name = ro.get("font", o["font"])
                        f.size = Pt(ro.get("size", p.get("size", o["size"])))
                        f.bold = ro.get("bold", o["bold"])
                        f.color.rgb = rgb(ro.get("color", o["color"]))
        if sl.notes:
            slide.notes_slide.notes_text_frame.text = sl.notes
    prs.core_properties.title = "BillBuddy — CS02310 Semester Project"
    prs.core_properties.author = ", ".join(t[0] for t in TEAM)
    prs.save(OUT)


# ------------------------------------------------------------------ HTML preview backend (QA)
def build_html():
    PX = 96
    out = []
    for idx, sl in enumerate(slides, 1):
        bg = f"#{INK}" if sl.dark else "#fff"
        parts = [f'<div class="s" style="background:{bg}"><span class="tag">{idx}</span>']
        for el in sl.els:
            k = el[0]
            if k == "rect":
                _, x, y, w, h, fill, r, line = el
                parts.append(f'<div style="left:{x*PX}px;top:{y*PX}px;width:{w*PX}px;height:{h*PX}px;'
                             f'background:#{fill};border-radius:{r*PX}px"></div>')
            elif k == "circle":
                _, x, y, d, fill = el
                parts.append(f'<div style="left:{x*PX}px;top:{y*PX}px;width:{d*PX}px;height:{d*PX}px;'
                             f'background:#{fill};border-radius:50%"></div>')
            elif k == "img":
                _, path, x, y, w, h = el
                parts.append(f'<img src="file:///{path.replace(os.sep, "/")}" style="left:{x*PX}px;top:{y*PX}px;'
                             f'width:{w*PX}px;height:{h*PX}px">')
            else:
                _, x, y, w, h, paras, o = el
                jc = {"t": "flex-start", "m": "center", "b": "flex-end"}[o["valign"]]
                ps = []
                for p in paras:
                    al = {"l": "left", "c": "center", "r": "right"}[p.get("align", o["align"])]
                    runs = "".join(
                        f'<span style="font-weight:{"700" if ro.get("bold", o["bold"]) else "400"};'
                        f'color:#{ro.get("color", o["color"])};font-size:{ro.get("size", p.get("size", o["size"]))}pt;'
                        f'font-family:{ro.get("font", o["font"])}">{H.escape(t)}</span>' for t, ro in p["runs"])
                    bul = ' class="b"' if p.get("bullet") else ""
                    ps.append(f'<p{bul} style="text-align:{al};margin:0 0 {p.get("after", 6)}pt">{runs}</p>')
                parts.append(f'<div class="t" style="left:{x*PX}px;top:{y*PX}px;width:{w*PX}px;height:{h*PX}px;'
                             f'justify-content:{jc}">{"".join(ps)}</div>')
        parts.append("</div>")
        out.append("".join(parts))
    css = """body{margin:0;background:#9CA3AF;display:flex;flex-wrap:wrap;gap:16px;padding:16px;width:2600px}
.s{position:relative;width:1280px;height:720px;overflow:hidden;flex:none}
.s>*{position:absolute}.t{display:flex;flex-direction:column;line-height:1.2;outline:1px dashed rgba(255,0,0,.25)}
.t p.b{padding-left:.28in;text-indent:-.28in}.t p.b:before{content:"•";display:inline-block;width:.28in;text-indent:0}
.tag{right:6px;top:4px;font:12px sans-serif;color:#f00;z-index:9}"""
    js = """window.addEventListener('load',()=>{const bad=[];document.querySelectorAll('.t').forEach((t,i)=>{
if(t.scrollHeight>t.clientHeight+2||t.scrollWidth>t.clientWidth+2){t.style.outline='3px solid red';
bad.push(t.closest('.s').querySelector('.tag').textContent+':'+t.textContent.slice(0,30));}});
document.body.setAttribute('data-overflow',bad.join(' | ')||'none');});"""
    with open(A("slides_preview.html"), "w", encoding="utf-8") as f:
        f.write(f"<!doctype html><html><head><meta charset='utf-8'><style>{css}</style><script>{js}</script>"
                f"</head><body>{''.join(out)}</body></html>")


if __name__ == "__main__":
    build_pptx()
    build_html()
    print(f"{len(slides)} slides -> {os.path.basename(OUT)} + slides_preview.html")
