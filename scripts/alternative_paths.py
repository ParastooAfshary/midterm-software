"""Ordered business decisions for independent activity paths.

Each check contains the action, success predicate and rejected outcome.
Read-only empty results are normal alternatives.
"""
PATHS = [
("ثبت‌نام", [
 ("Read username and password","Username nonempty?","Empty username"),
 ("Check password","Password at least 8 characters?","Short password"),
 ("Look up username","Username available?","Duplicate username"),
], ["Hash password","Save user","Show registration success"]),
("ورود", [
 ("Find username","User exists?","Unknown username"),
 ("Verify hash","Password matches?","Incorrect password"),
], ["Set session","Show login success"]),
("خروج", [], ["Clear session","Show guest menu"]),
("ایجاد فهرست", [
 ("Check session","Session active?","Guest"),
 ("Check trimmed name","Length 1 to 40?","Invalid name length"),
 ("Check owner names","Name available?","Duplicate list name"),
], ["Save list","Show creation success"]),
("مشاهده فهرست‌ها", [
 ("Check session","Session active?","Guest"),
], ["Read owner lists","Count incomplete tasks","Display summaries"]),
("حذف فهرست", [
 ("Check session","Session active?","Guest"),
 ("Find owned list","List available to owner?","List not found"),
 ("Read list tasks","List empty?","List contains tasks"),
], ["Delete list","Show deletion success"]),
("افزودن کار", [
 ("Check session","Session active?","Guest"),
 ("Find owned list","List available to owner?","List not found"),
 ("Check title","Title length 1 to 80?","Invalid title"),
 ("Check priority","Priority valid?","Invalid priority"),
 ("Check deadline","Date absent or today and later?","Invalid deadline"),
], ["Create pending task","Save task","Show task ID"]),
("مشاهده کارها", [
 ("Check session","Session active?","Guest"),
 ("Find owned list","List available to owner?","List not found"),
], ["Read tasks","Display task fields"]),
("ویرایش کار", [
 ("Check session","Session active?","Guest"),
 ("Find owned task","Task available to owner?","Task not found"),
 ("Check status","Task incomplete?","Task completed"),
 ("Check title","Title length 1 to 80?","Invalid title"),
 ("Check priority","Priority valid?","Invalid priority"),
 ("Check deadline","Date absent or today and later?","Invalid deadline"),
], ["Save replacement task","Show edit success"]),
("تغییر وضعیت", [
 ("Check session","Session active?","Guest"),
 ("Find owned task","Task available to owner?","Task not found"),
 ("Compare status","Requested state differs?","Same state"),
], ["Save status","Show status success"]),
("حذف کار", [
 ("Check session","Session active?","Guest"),
 ("Find owned task","Task available to owner?","Task not found"),
 ("Ask for confirmation","Confirmed?","Cancelled"),
], ["Delete task","Show deletion success"]),
("کارهای عقب‌افتاده", [
 ("Check session","Session active?","Guest"),
], ["Read owned lists","Filter incomplete tasks before today","Sort by date then ID","Display tasks and list names"]),
]
EMPTY = {
 5: [("Read owner lists","Any lists?","No lists","Show empty message")],
 8: [("Read tasks","Any tasks?","No tasks","Show empty list message"),
     ("Read task deadline","Deadline present?","No deadline","Show no deadline")],
 12:[("Filter overdue tasks","Any overdue tasks?","No overdue tasks","Show empty message")],
}
