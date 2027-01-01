package dailytasks.service;

import dailytasks.model.*;
import java.time.*;
import java.util.*;

public class TaskManager {
    private final Map<Long, User> users = new LinkedHashMap<>();
    private final Map<Long, TaskList> lists = new LinkedHashMap<>();
    private final Map<Long, Task> tasks = new LinkedHashMap<>();
    private final PasswordHasher hasher = new PasswordHasher();
    private final Clock clock;
    private Long session;
    private long nextUser = 1, nextList = 1, nextTask = 1;

    public TaskManager(Clock clock) {
        this.clock = clock;
    }

    public void register(String username, String password) {
        String name = clean(username);
        if (name.isEmpty() || password == null || password.length() < 8)
            throw new RuleViolation("نام کاربری و رمز حداقل ۸ نویسه‌ای لازم است.");
        if (users.values().stream().anyMatch(u -> u.username().equals(name)))
            throw new RuleViolation("نام کاربری تکراری است.");
        User user = new User(nextUser, name, hasher.hash(password));
        users.put(nextUser++, user);
    }

    public void login(String username, String password) {
        session = null;
        User user = users.values().stream().filter(u -> u.username().equals(clean(username))).findFirst().orElse(null);
        if (user == null || password == null || !hasher.matches(password, user.passwordHash()))
            throw new RuleViolation("نام کاربری یا رمز عبور نادرست است.");
        session = user.id();
    }

    public void logout() { session = null; }
    public boolean loggedIn() { return session != null; }
    private long owner() {
        if (session == null) throw new RuleViolation("ابتدا وارد حساب شوید.");
        return session;
    }
    private String clean(String s) { return s == null ? "" : s.trim(); }
    private TaskList ownedList(long id) {
        long owner = owner();
        TaskList list = lists.get(id);
        if (list == null || list.ownerId() != owner) throw new RuleViolation("مورد یافت نشد");
        return list;
    }
    private Task ownedTask(long id) {
        owner();
        Task task = tasks.get(id);
        if (task == null) throw new RuleViolation("مورد یافت نشد");
        ownedList(task.listId());
        return task;
    }
    public TaskList createList(String name) {
        long owner = owner();
        String value = clean(name);
        if (value.isEmpty() || value.length() > 40) throw new RuleViolation("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        if (lists.values().stream().anyMatch(l -> l.ownerId() == owner && l.name().equals(value)))
            throw new RuleViolation("نام فهرست تکراری است.");
        TaskList list = new TaskList(nextList++, owner, value);
        lists.put(list.id(), list);
        return list;
    }
    public record ListSummary(long id, String name, long remaining) {}
    public List<ListSummary> listSummaries() {
        long owner = owner();
        return lists.values().stream().filter(l -> l.ownerId() == owner)
            .map(l -> new ListSummary(l.id(), l.name(), tasks.values().stream()
                .filter(t -> t.listId() == l.id() && !t.completed()).count())).toList();
    }
    public void deleteList(long id) {
        ownedList(id);
        if (tasks.values().stream().anyMatch(t -> t.listId() == id))
            throw new RuleViolation("فهرست دارای کار است و حذف نمی‌شود.");
        lists.remove(id);
    }
    private String validateTask(String title, Priority priority, LocalDate due) {
        String value = clean(title);
        if (value.isEmpty() || value.length() > 80) throw new RuleViolation("عنوان باید بین ۱ تا ۸۰ نویسه باشد.");
        if (priority == null) throw new RuleViolation("اولویت نامعتبر است.");
        if (due != null && due.isBefore(LocalDate.now(clock))) throw new RuleViolation("مهلت باید امروز یا بعد از آن باشد.");
        return value;
    }
    public Task addTask(long listId, String title, Priority priority, LocalDate due) {
        ownedList(listId);
        String value = validateTask(title, priority, due);
        Task task = new Task(nextTask++, listId, value, priority, due, false);
        tasks.put(task.id(), task);
        return task;
    }
    public List<Task> tasksInList(long listId) {
        ownedList(listId);
        return tasks.values().stream().filter(t -> t.listId() == listId).toList();
    }
    public Task editTask(long id, String title, Priority priority, LocalDate due) {
        Task old = ownedTask(id);
        if (old.completed()) throw new RuleViolation("کار انجام‌شده قابل ویرایش نیست.");
        String value = validateTask(title, priority, due);
        Task updated = new Task(id, old.listId(), value, priority, due, false);
        tasks.put(id, updated);
        return updated;
    }
    public void setCompleted(long id, boolean completed) {
        Task old = ownedTask(id);
        if (old.completed() == completed) throw new RuleViolation("وضعیت کار تغییری نکرده است.");
        tasks.put(id, new Task(id, old.listId(), old.title(), old.priority(), old.due(), completed));
    }
    public boolean deleteTask(long id, boolean confirmed) {
        ownedTask(id);
        if (!confirmed) return false;
        tasks.remove(id);
        return true;
    }
    public record Overdue(Task task, String listName) {}
    public List<Overdue> overdue() {
        long owner = owner();
        LocalDate today = LocalDate.now(clock);
        return tasks.values().stream().filter(t -> !t.completed() && t.due() != null && t.due().isBefore(today))
            .filter(t -> lists.get(t.listId()).ownerId() == owner)
            .sorted(Comparator.comparing(Task::due).thenComparingLong(Task::id))
            .map(t -> new Overdue(t, lists.get(t.listId()).name())).toList();
    }
}
