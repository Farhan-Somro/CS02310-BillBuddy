"""Generates the BillBuddy use case and architecture diagrams as SVG files.

Run:  python docs/diagrams/make_diagrams.py
Then the PNGs are rendered with headless Chrome (see docs/build_docs.sh).
"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))
FONT = "Segoe UI, Arial, sans-serif"
INDIGO, VIOLET, INK, GREY = "#4F46E5", "#8B5CF6", "#111827", "#6B7280"


def esc(t):
    return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def text(x, y, s, size=14, weight="normal", fill=INK, anchor="middle"):
    return (f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" font-weight="{weight}" '
            f'fill="{fill}" text-anchor="{anchor}" dominant-baseline="middle">{esc(s)}</text>')


def svg(w, h, body):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">'
            f'<defs><marker id="arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" '
            f'orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="{GREY}"/></marker></defs>'
            f'<rect width="{w}" height="{h}" fill="white"/>{body}</svg>')


# ---------------------------------------------------------------- Use case diagram

def actor(x, y, label, sub=None):
    p = [f'<circle cx="{x}" cy="{y}" r="14" fill="none" stroke="{INK}" stroke-width="2"/>',
         f'<line x1="{x}" y1="{y+14}" x2="{x}" y2="{y+52}" stroke="{INK}" stroke-width="2"/>',
         f'<line x1="{x-24}" y1="{y+28}" x2="{x+24}" y2="{y+28}" stroke="{INK}" stroke-width="2"/>',
         f'<line x1="{x}" y1="{y+52}" x2="{x-20}" y2="{y+82}" stroke="{INK}" stroke-width="2"/>',
         f'<line x1="{x}" y1="{y+52}" x2="{x+20}" y2="{y+82}" stroke="{INK}" stroke-width="2"/>',
         text(x, y + 102, label, 15, "bold")]
    if sub:
        p.append(text(x, y + 120, sub, 12, fill=GREY))
    return "".join(p)


def use_case_diagram():
    W, H = 1400, 1000
    parts = []
    bx, by, bw, bh = 250, 40, 830, 930
    parts.append(f'<rect x="{bx}" y="{by}" width="{bw}" height="{bh}" rx="18" fill="#F8F8FF" stroke="{INDIGO}" stroke-width="2"/>')
    parts.append(text(bx + bw / 2, by + 26, "BillBuddy Android App", 18, "bold", INDIGO))

    # Right column: use cases that talk to a backend service, grouped by service (top to bottom)
    right_labels = ["Register", "Login", "Reset password", "Logout",
                    "Edit profile & currency", "Create group", "Edit / delete group", "Add expense",
                    "Edit expense", "Delete expense", "Settle up (mark paid)", "Undo settlement",
                    "Send feedback"]
    # Left column: read-only use cases (data arrives live from Firestore snapshot listeners)
    left = [("View expense list", 300), ("Search & filter expenses", 410),
            ("View expense details", 560), ("View balances", 700)]
    c1x, c2x, rx, ry = 470, 860, 150, 26
    pos = {l: (c1x, y) for l, y in left}
    for i, l in enumerate(right_labels):
        pos[l] = (c2x, 110 + i * 64)

    ux, uy = 110, 420
    parts.append(actor(ux, uy, "User", "(roommate)"))
    fx = 1260
    actors_r = {"Firebase Auth": 150, "Cloud Firestore": 470, "Realtime Database": 800}
    for name, y in actors_r.items():
        parts.append(actor(fx, y, name, "«system»"))

    for label, (x, y) in pos.items():
        if label == "Search & filter expenses" or label == "Undo settlement":
            continue  # reached through «extend», not directly
        parts.append(f'<line x1="{ux+28}" y1="{uy+30}" x2="{x-rx}" y2="{y}" stroke="#C7C9D9" stroke-width="1.3"/>')

    links = {
        "Firebase Auth": ["Register", "Login", "Reset password", "Logout"],
        "Cloud Firestore": ["Register", "Edit profile & currency", "Create group", "Edit / delete group",
                            "Add expense", "Edit expense", "Delete expense", "Settle up (mark paid)",
                            "Undo settlement"],
        "Realtime Database": ["Send feedback"],
    }
    colors = {"Firebase Auth": "#F59E0B", "Cloud Firestore": "#10B981", "Realtime Database": "#EC4899"}
    for a, ucs in links.items():
        ay = actors_r[a] + 30
        for uc in ucs:
            x, y = pos[uc]
            parts.append(f'<line x1="{fx-28}" y1="{ay}" x2="{x+rx}" y2="{y}" stroke="{colors[a]}" '
                         f'stroke-width="1.4" stroke-dasharray="5 4"/>')

    # «extend»: arrow goes FROM the extending use case TO the base use case
    def extend(ext, base, side):
        (x1, y1), (x2, y2) = pos[ext], pos[base]
        sy, ey = (y1 - ry, y2 + ry) if y1 > y2 else (y1 + ry, y2 - ry)
        parts.append(f'<line x1="{x1}" y1="{sy}" x2="{x2}" y2="{ey}" stroke="{GREY}" stroke-width="1.5" '
                     f'stroke-dasharray="6 4" marker-end="url(#arr)"/>')
        parts.append(text(x1 + side, (y1 + y2) / 2, "«extend»", 11, fill=GREY))

    extend("Search & filter expenses", "View expense list", 52)
    extend("Undo settlement", "Settle up (mark paid)", 52)

    for label, (x, y) in pos.items():
        parts.append(f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="white" stroke="{INDIGO}" stroke-width="2"/>')
        parts.append(text(x, y, label, 14))

    # notes + legend
    parts.append(text(c1x, 140, "Read-only use cases (left) receive", 12, fill=GREY))
    parts.append(text(c1x, 160, "data live from Cloud Firestore", 12, fill=GREY))
    parts.append(text(c1x, 180, "through addSnapshotListener().", 12, fill=GREY))
    ly = 800
    parts.append(text(c1x - 150, ly, "Legend:", 13, "bold", anchor="start"))
    items = [("#C7C9D9", "User association", False), ("#F59E0B", "Firebase Auth", True),
             ("#10B981", "Cloud Firestore", True), ("#EC4899", "Realtime Database", True),
             (GREY, "«extend» (optional step)", True)]
    for i, (c, lab, dash) in enumerate(items):
        yy = ly + 28 + i * 24
        da = ' stroke-dasharray="5 4"' if dash else ""
        parts.append(f'<line x1="{c1x-150}" y1="{yy}" x2="{c1x-110}" y2="{yy}" stroke="{c}" stroke-width="2"{da}/>')
        parts.append(text(c1x - 100, yy, lab, 12, anchor="start"))
    return svg(W, H, "".join(parts))


# ---------------------------------------------------------------- Architecture diagram

def box(x, y, w, h, title, lines, fill, stroke, title_fill=INK):
    p = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="12" fill="{fill}" stroke="{stroke}" stroke-width="1.8"/>',
         text(x + w / 2, y + 22, title, 14, "bold", title_fill)]
    for i, l in enumerate(lines):
        p.append(text(x + w / 2, y + 46 + i * 19, l, 12, fill="#374151"))
    return "".join(p)


def band(y, h, label, color):
    return (f'<rect x="20" y="{y}" width="1460" height="{h}" rx="16" fill="{color}" fill-opacity="0.07" '
            f'stroke="{color}" stroke-opacity="0.35" stroke-width="1.5"/>'
            f'<text x="44" y="{y + h / 2}" font-family="{FONT}" font-size="15" font-weight="bold" fill="{color}" '
            f'text-anchor="middle" dominant-baseline="middle" transform="rotate(-90 44 {y + h / 2})">{esc(label)}</text>')


def arrow(x1, y1, x2, y2, label=None, both=False):
    s = (f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{GREY}" stroke-width="1.8" marker-end="url(#arr)"'
         + (' marker-start="url(#arr)"' if both else "") + "/>")
    if label:
        mx, my = (x1 + x2) / 2, (y1 + y2) / 2
        s += (f'<rect x="{mx - len(label) * 3.4 - 6}" y="{my - 10}" width="{len(label) * 6.8 + 12}" height="20" rx="6" '
              f'fill="white" stroke="#E5E7EB"/>' + text(mx, my, label, 11, fill=GREY))
    return s


def architecture_diagram():
    W, H = 1500, 1060
    P = []
    P.append(text(W / 2, 28, "BillBuddy — Complete Architecture", 20, "bold", INDIGO))

    # Layer bands
    P.append(band(50, 300, "UI LAYER", INDIGO))
    P.append(band(370, 170, "ADAPTERS & LOGIC", VIOLET))
    P.append(band(560, 170, "MODELS", "#0EA5E9"))
    P.append(band(750, 290, "DATA & SERVICES", "#10B981"))

    soft, line = "#EEF2FF", INDIGO
    # Activities
    P.append(box(80, 70, 330, 260, "Activities (screens)", [
        "SplashActivity — animated logo, auth check",
        "LoginActivity / SignUpActivity",
        "HomeActivity — BottomNavigationView",
        "AddExpenseActivity — add / edit form",
        "ExpenseDetailsActivity — read + Glide",
        "AddGroupActivity / EditGroupActivity",
        "", "Layouts: activity_*.xml (8 activities + 4 fragments)"], soft, line))
    # Fragments
    P.append(box(440, 70, 330, 260, "Fragments (in HomeActivity)", [
        "ExpensesFragment — list, search, filter",
        "GroupsFragment — group list",
        "BalancesFragment — who owes whom",
        "ProfileFragment — name, currency,",
        "       feedback, logout",
        "", "Loaded with FragmentManager.replace()",
        "Layouts: fragment_*.xml"], soft, line))
    # UI resources
    P.append(box(800, 70, 300, 260, "Theme & resources", [
        "Material 3 theme (indigo → violet)",
        "Light + dark colours",
        "Vector icons, wave_bg.xml",
        "Gradient headers, CardView items",
        "Custom launcher icon",
        "Local images: logo, drawables",
        "Online images: Picsum via Glide"], "#F5F3FF", VIOLET))
    # Intents box
    P.append(box(1130, 70, 330, 260, "Navigation & data passing", [
        "Intent + putExtra(\"expense\", Expense)",
        "  → ExpenseDetails / AddExpense",
        "putExtra(\"group\") → EditGroupActivity",
        "putExtra(\"groupId\") → AddExpense",
        "putExtra(\"email\") SignUp → Login",
        "getSerializableExtra / getStringExtra",
        "", "Back navigation + onResume refresh"], soft, line))

    # Adapters & logic
    P.append(box(80, 390, 330, 130, "RecyclerView adapters", [
        "ExpenseAdapter + ViewHolder",
        "GroupAdapter + ViewHolder",
        "item_expense.xml, group_item.xml (CardView)"], "#F5F3FF", VIOLET))
    P.append(box(440, 390, 330, 130, "BalanceCalculator", [
        "netBalances() — paid minus fair share",
        "settleUp() — fewest payments (greedy)",
        "Pure Java, covered by JUnit tests"], "#F5F3FF", VIOLET))
    P.append(box(800, 390, 300, 130, "UiUtils", [
        "money() — currency format (Rs default)",
        "avatars, dates (UTC), field errors",
        "friendlyAuthError(), currentUid()"], "#F5F3FF", VIOLET))
    P.append(box(1130, 390, 330, 130, "Glide (image loading)", [
        "Glide.with(ctx).load(url)",
        "placeholder / error = local drawable",
        "centerCrop into ImageView"], "#F5F3FF", VIOLET))

    # Models
    mf, ms = "#F0F9FF", "#0EA5E9"
    P.append(box(80, 580, 330, 130, "Expense (Serializable)", [
        "id, groupId, groupName, title, amount,",
        "paidBy, splitAmong[], category, notes,",
        "createdBy, date, createdAt"], mf, ms))
    P.append(box(440, 580, 330, 130, "Group (Serializable)", [
        "id, name, members[],",
        "createdBy, createdAt"], mf, ms))
    P.append(box(800, 580, 300, 130, "User", [
        "uid, name, email, createdAt"], mf, ms))
    P.append(box(1130, 580, 330, 130, "Feedback (HashMap)", [
        "message, uid, email,",
        "createdAt (ServerValue.TIMESTAMP)"], mf, ms))

    # Data
    df, ds = "#ECFDF5", "#10B981"
    P.append(box(80, 790, 330, 220, "SharedPreferences", [
        "BillBuddyPrefs (session):",
        "isLoggedIn, userId, userName, userEmail",
        "", "BillBuddySettings (kept on logout):",
        "currencyIndex (default PKR)"], df, ds))
    P.append(box(440, 790, 330, 220, "Firebase Authentication", [
        "Email + password sign up / login",
        "Password reset email",
        "currentUser checked on app start",
        "signOut() on logout"], "#FFFBEB", "#F59E0B"))
    P.append(box(800, 790, 300, 220, "Cloud Firestore (asia-south1)", [
        "users/{uid}",
        "groups/{id}",
        "expenses/{id}",
        "addSnapshotListener() live updates",
        "Rules: owner-only (createdBy)"], df, ds))
    P.append(box(1130, 790, 330, 220, "Realtime Database (asia-se1)", [
        "/feedback/{pushId}",
        "push().setValue(map)",
        "Rules: signed-in users can append,",
        "nobody can read from the app"], "#FDF2F8", "#EC4899"))

    # Arrows (data flow)
    P.append(arrow(245, 330, 245, 388, "uses"))
    P.append(arrow(605, 330, 605, 388, "calculates"))
    P.append(arrow(245, 520, 245, 578, "binds"))
    P.append(arrow(605, 520, 605, 578, "reads"))
    P.append(arrow(1295, 330, 1295, 388, "loads images"))
    P.append(arrow(950, 330, 950, 388, "formats"))
    P.append(arrow(245, 710, 245, 788, "session / settings", both=True))
    P.append(arrow(605, 710, 605, 788, "register / login", both=True))
    P.append(arrow(950, 710, 950, 788, "CRUD + snapshots", both=True))
    P.append(arrow(1295, 710, 1295, 788, "push feedback"))
    return svg(W, H, "".join(P))


if __name__ == "__main__":
    with open(os.path.join(HERE, "use_case_diagram.svg"), "w", encoding="utf-8") as f:
        f.write(use_case_diagram())
    with open(os.path.join(HERE, "architecture_diagram.svg"), "w", encoding="utf-8") as f:
        f.write(architecture_diagram())
    print("wrote use_case_diagram.svg and architecture_diagram.svg")
