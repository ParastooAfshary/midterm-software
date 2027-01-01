"""Generate editable PlantUML and Graphviz sources and rendered SVG diagrams."""
from pathlib import Path
import json
import subprocess

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "diagrams"
OUT.mkdir(parents=True, exist_ok=True)
Q = lambda s: json.dumps(s, ensure_ascii=False)

def render(name, body, plant):
    dot = 'digraph G {\n graph [bgcolor="white" pad="0.15" nodesep="0.25" ranksep="0.35"];\n node [fontname="DejaVu Sans" fontsize=11 shape=box style="rounded,filled" fillcolor="#f5f5f5" color="#333333"];\n edge [fontname="DejaVu Sans" fontsize=10 color="#333333"];\n' + body + '\n}\n'
    (OUT / (name + ".dot")).write_text(dot, encoding="utf-8")
    (OUT / (name + ".puml")).write_text(plant, encoding="utf-8")
    subprocess.run(["dot", "-Tsvg", str(OUT / (name + ".dot")), "-o", str(OUT / (name + ".svg"))], check=True)

def node(name, label, shape="box"):
    return f'{name} [label={Q(label)} shape={shape}];\n'

def edge(a, b, label=""):
    return f'{a} -> {b}' + (f' [label={Q(label)}]' if label else '') + ';\n'

# Each item contains a role and its main activities. Decisions name the rejected path.
stories = [
("Register", "Guest", [("Enter username and password", ""), ("Validate required fields and password length", "Invalid input"), ("Check unique trimmed username", "Duplicate username"), ("Hash password with salt", ""), ("Save user", "")], "Show registration success"),
("Login", "Guest", [("Enter credentials", ""), ("Find trimmed username", "Unknown user"), ("Verify password hash", "Incorrect password"), ("Set session user", "")], "Show login success"),
("Logout", "User", [("Request logout", ""), ("Clear session", "")], "Return to guest menu"),
("Create list", "User", [("Require session", "Guest"), ("Validate trimmed list name", "Invalid name"), ("Check owner name uniqueness", "Duplicate name"), ("Save owned list", "")], "Show list created"),
("List summaries", "User", [("Require session", "Guest"), ("Find lists by owner", ""), ("Count incomplete tasks per list", ""), ("Display summaries including zero", "")], "Show empty message if no lists"),
("Delete list", "User", [("Require session and owned list", "Unavailable list"), ("Check all tasks in list", "List contains tasks"), ("Delete empty list", "")], "Show deletion success"),
("Add task", "User", [("Require session and owned list", "Unavailable list"), ("Validate title priority and date", "Invalid values"), ("Create incomplete task", ""), ("Save task", "")], "Show task ID"),
("List tasks", "User", [("Require session and owned list", "Unavailable list"), ("Find tasks in list", ""), ("Display task fields or empty message", "")], "Finish"),
("Edit task", "User", [("Require session and owned task", "Unavailable task"), ("Check task is incomplete", "Completed task"), ("Validate all new values", "Invalid values"), ("Save replacement task", "")], "Show edit success"),
("Change status", "User", [("Require session and owned task", "Unavailable task"), ("Check requested state differs", "Same state"), ("Save new status", ""), ], "Show status success"),
("Delete task", "User", [("Require session and owned task", "Unavailable task"), ("Ask for confirmation", "Cancelled"), ("Delete task", "")], "Show deletion success"),
("Overdue tasks", "User", [("Require session", "Guest"), ("Read tasks from owned lists", ""), ("Filter incomplete tasks before today", ""), ("Sort by due date then ID", ""), ("Display tasks and list names", "")], "Show empty message if none"),
]
# Each rejection has an explicit predicate for the success branch.
predicates = {
    "Invalid input": "Required fields and password valid?",
    "Duplicate username": "Username available?",
    "Unknown user": "User exists?",
    "Incorrect password": "Hash matches?",
    "Guest": "Session active?",
    "Invalid name": "Name length 1 to 40?",
    "Duplicate name": "Name available for owner?",
    "Unavailable list": "Session and ownership valid?",
    "List contains tasks": "List empty?",
    "Invalid values": "Values valid?",
    "Unavailable task": "Session and ownership valid?",
    "Completed task": "Task incomplete?",
    "Same state": "State differs?",
    "Cancelled": "Confirmed?"
}
def activity_role(action, first, actor):
    if first and action.startswith(("Enter", "Request")):
        return actor
    if action.startswith(("Save", "Delete", "Find", "Read")):
        return "Service / repository"
    if action.startswith(("Display", "Show")):
        return "CLI"
    return "Service"

for i, (title, actor, steps, result) in enumerate(stories, 1):
    body = node("start", "", "circle") + node("end", "", "doublecircle")
    body += node("ok", result) + edge("ok", "end") + edge("start", "s0")
    plant = ["@startuml", "title US " + str(i) + " " + title, "start", ":" + actor + " requests " + title + ";"]
    for j, (action, failure) in enumerate(steps):
        target = f"s{j+1}" if j+1 < len(steps) else "ok"
        body += node(f"s{j}", f"{i}.{j+1} {activity_role(action, j == 0, actor)}\n{action}")
        if failure:
            body += node(f"d{j}", predicates[failure], "diamond")
            body += edge(f"s{j}", f"d{j}") + edge(f"d{j}", target, "Yes")
            body += node(f"f{j}", failure + "\nNo data change")
            body += edge(f"d{j}", f"f{j}", "No") + edge(f"f{j}", "end")
            body += f"{{rank=same; d{j}; f{j};}}\n"
            plant += [":" + action + ";", "if (" + predicates[failure] + ") then (yes)"]
        else:
            body += edge(f"s{j}", target)
            plant += [":" + action + ";"]
    # Close nested decisions after the success path.
    plant += [":" + result + ";"]
    for _, failure in reversed(steps):
        if failure:
            plant += ["else (no)", ":" + failure + ". No data change;", "stop", "endif"]
    plant += ["stop", "@enduml"]
    render(f"activity-{i:02}", body, "\n".join(plant) + "\n")

def classes(name, definitions, relations):
    body = 'node [shape=plain style=""];\n'
    if name == "domain-class":
        body = "graph [rankdir=LR];\n" + body
    plant = ["@startuml", "skinparam monochrome true"]
    for cls, fields in definitions.items():
        rows = "".join('<TR><TD ALIGN="LEFT">' + line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + '</TD></TR>' for line in fields)
        label = f'<<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="0" CELLPADDING="5"><TR><TD BGCOLOR="#dddddd"><B>{cls}</B></TD></TR>{rows}</TABLE>>'
        body += f'{cls} [label={label}];\n'
        is_interface = "<<interface>>" in fields
        plant += [("interface " if is_interface else "class ") + cls + " {"] + [
            f for f in fields if f != "<<interface>>"
        ] + ["}"]
    for a,b,label,kind in relations:
        extra = ' style="dashed"' if kind == "empty" else ""
        body += f'{a} -> {b} [label={Q(label)} arrowhead={Q(kind)}{extra}];\n'
        arrow = "..|>" if kind == "empty" else "-->"
        plant += [f'{a} {arrow} {b} : {label}']
    plant += ["@enduml"]
    render(name, body, "\n".join(plant) + "\n")

classes("domain-class", {
"User":["id: long", "username: String", "passwordHash: String"],
"TaskList":["id: long", "ownerId: long", "name: String"],
"Task":["id: long", "listId: long", "title: String", "priority: Priority", "due: LocalDate [0..1]", "completed: boolean"],
"Priority":["LOW", "MEDIUM", "HIGH"],
"LocalDate":["ISO Gregorian date"]
}, [("User","TaskList","1 owns 0..*","vee"),("TaskList","Task","1 contains 0..*","vee"),
    ("Task","Priority","1","vee"),("Task","LocalDate","0..1","vee")])

classes("facade-class", {
"TaskManager":["- auth: AuthService", "- lists: ListService", "- tasks: TaskService",
"+ register(name: String, password: String): void", "+ login(name: String, password: String): void",
"+ logout(): void", "+ loggedIn(): boolean", "+ createList(name: String): TaskList",
"+ listSummaries(): List<Summary>", "+ deleteList(id: long): void",
"+ addTask(id: long, title: String, priority: Priority, due: LocalDate): Task",
"+ tasksInList(id: long): List<Task>",
"+ editTask(id: long, title: String, priority: Priority, due: LocalDate): Task",
"+ setCompleted(id: long, completed: boolean): void",
"+ deleteTask(id: long, confirmed: boolean): boolean", "+ overdue(): List<Overdue>"],
"AuthService":[], "ListService":[], "TaskService":[]
}, [("TaskManager","AuthService","delegates","vee"),("TaskManager","ListService","delegates","vee"),
("TaskManager","TaskService","delegates","vee")])

classes("service-class", {
"AuthService":["- users: UserRepository", "- hasher: PasswordHasher", "- session: Long [0..1]",
"+ register(username: String, password: String): void", "+ login(username: String, password: String): void",
"+ logout(): void", "+ loggedIn(): boolean", "+ requireUser(): long"],
"ListService":["- auth: AuthService", "- lists: ListRepository", "- tasks: TaskRepository",
"+ requireOwned(id: long): TaskList", "+ create(name: String): TaskList",
"+ summaries(): List<Summary>", "+ ownedLists(): List<TaskList>", "+ delete(id: long): void"],
"TaskService":["- lists: ListService", "- tasks: TaskRepository", "- clock: Clock",
"+ add(listId: long, title: String, priority: Priority, due: LocalDate): Task",
"+ inList(id: long): List<Task>",
"+ edit(id: long, title: String, priority: Priority, due: LocalDate): Task",
"+ setCompleted(id: long, completed: boolean): void",
"+ delete(id: long, confirmed: boolean): boolean", "+ overdue(): List<Overdue>"]
}, [("ListService","AuthService","uses","vee"),
("TaskService","ListService","uses","vee")])

classes("repository-class", {
"UserRepository":["<<interface>>", "+ nextId(): long", "+ findByUsername(username: String): Optional<User>", "+ save(user: User): void"],
"ListRepository":["<<interface>>", "+ nextId(): long", "+ findById(id: long): Optional<TaskList>",
"+ findByOwner(ownerId: long): List<TaskList>", "+ save(list: TaskList): void", "+ delete(id: long): void"],
"TaskRepository":["<<interface>>", "+ nextId(): long", "+ findById(id: long): Optional<Task>",
"+ findByList(listId: long): List<Task>", "+ save(task: Task): void", "+ delete(id: long): void"],
"MemoryUsers":["- data: Map", "- sequence: long"],
"MemoryLists":["- data: Map", "- sequence: long"],
"MemoryTasks":["- data: Map", "- sequence: long"]
}, [("MemoryUsers","UserRepository","implements","empty"),
("MemoryLists","ListRepository","implements","empty"),
("MemoryTasks","TaskRepository","implements","empty")])

body = node("u","user1 : User\nid = 1\nusername = parpar\npasswordHash = [redacted]")
body += node("l","study : TaskList\nid = 1\nownerId = 1\nname = Study")
body += node("t","read : Task\nid = 1\nlistId = 1\ntitle = Read\npriority = HIGH\ndue = null\ncompleted = false")
body += edge("u","l","owns") + edge("l","t","contains")
render("object",body,"""@startuml
object "user1 : User" as u
object "study : TaskList" as l
object "read : Task" as t
u : id = 1
u : username = parpar
u : passwordHash = [redacted]
l : id = 1
l : ownerId = 1
l : name = Study
t : id = 1
t : listId = 1
t : title = Read
t : priority = HIGH
t : due = null
t : completed = false
u --> l : owns
l --> t : contains
@enduml
""")
def simple(name, labels, links, kind):
    b = "".join(node(k,v) for k,v in labels.items())
    b += "".join(edge(a,c,l) for a,c,l in links)
    p = ["@startuml"]
    for k,v in labels.items():
        p.append(f'{kind} {Q(v.replace(chr(10), " "))} as {k}')
    p += [f'{a} --> {c} : {l}' for a,c,l in links] + ["@enduml"]
    render(name,b,"\n".join(p)+"\n")
simple("component", {"cli":"ConsoleApp","facade":"TaskManager","auth":"AuthService","lists":"ListService",
"tasks":"TaskService","repo":"Repository interfaces","mem":"Memory repositories","hash":"PasswordHasher"},
[("cli","facade","calls"),("facade","auth","delegates"),("facade","lists","delegates"),
("facade","tasks","delegates"),("tasks","lists","ownership"),("lists","auth","session"),
("auth","repo","user storage"),("lists","repo","list and task storage"),
("tasks","repo","task storage"),("mem","repo","implements"),("auth","hash","hash and verify")],"component")
simple("deployment", {"host":"User computer","jvm":"Java 17+ JVM\nDailyTasks application",
"ram":"Process memory\nUsers and lists and tasks","term":"Terminal\nStandard input and output"},
[("term","jvm","CLI streams"),("jvm","ram","in-process storage"),("host","jvm","runs"),("host","term","provides")],"node")

# Sequence diagram for the add-task scenario.
from xml.sax.saxutils import escape
participants = ["User", "ConsoleApp", "TaskManager", "TaskService", "ListService", "TaskRepository"]
messages = [(0,1,"Enter task details"),(1,2,"addTask"),(2,3,"add"),
            (3,4,"requireOwned"),(4,4,"Check session and list ownership"),
            (4,3,"Owned list"),(3,3,"Validate title and priority and date"),
            (3,5,"nextId and save"),(5,3,"Saved"),(3,2,"Task"),(2,1,"Task"),(1,0,"Show ID")]
xs = [90 + i*160 for i in range(6)]
height = 110 + len(messages)*42
svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="980" height="{height}" viewBox="0 0 980 {height}">',
       '<defs><marker id="arrow" markerWidth="9" markerHeight="9" refX="8" refY="4" orient="auto"><path d="M0 0 L8 4 L0 8Z" fill="#333"/></marker></defs>',
       '<rect width="100%" height="100%" fill="white"/>']
for x, name in zip(xs, participants):
    svg += [f'<rect x="{x-76}" y="12" width="152" height="36" rx="4" fill="#eee" stroke="#333"/>',
            f'<text x="{x}" y="35" text-anchor="middle" font-family="sans-serif" font-size="13">{name}</text>',
            f'<path d="M{x} 48 V{height-12}" stroke="#777" stroke-dasharray="5 4"/>']
for j,(a,b,label) in enumerate(messages):
    y = 78+j*42
    x1,x2 = xs[a],xs[b]
    if a == b:
        path=f'M{x1} {y} h38 v15 h-38'
        tx=x1+42
        anchor="start"
    else:
        path=f'M{x1} {y} H{x2}'
        tx=(x1+x2)/2
        anchor="middle"
    svg += [f'<path d="{path}" fill="none" stroke="#333" marker-end="url(#arrow)"/>',
            f'<text x="{tx}" y="{y-5}" text-anchor="{anchor}" font-family="sans-serif" font-size="12">{escape(label)}</text>']
svg += ['</svg>']
(OUT/"sequence-add.svg").write_text("".join(svg), encoding="utf-8")
p = ["@startuml"] + [f"participant {n}" for n in participants]
p += [f"{participants[a]} -> {participants[b]} : {label}" for a,b,label in messages]
p += ["@enduml"]
(OUT/"sequence-add.puml").write_text("\n".join(p)+"\n", encoding="utf-8")
