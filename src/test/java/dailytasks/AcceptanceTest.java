package dailytasks;

import dailytasks.memory.*;
import dailytasks.model.*;
import dailytasks.repository.*;
import dailytasks.service.*;
import dailytasks.cli.ConsoleApp;
import java.time.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class AcceptanceTest {
    private static int checks;
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T12:00:00Z"), ZoneOffset.UTC);
    private final MemoryUsers users = new MemoryUsers();
    private final MemoryLists lists = new MemoryLists();
    private final MemoryTasks tasks = new MemoryTasks();
    private final AuthService auth = new AuthService(users, new PasswordHasher());
    private final ListService listService = new ListService(auth, lists, tasks);
    private final TaskService taskService = new TaskService(listService, tasks, CLOCK);
    private final TaskManager manager = new TaskManager(auth, listService, taskService);

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }
    private static void rejected(Runnable action, String message) {
        try { action.run(); }
        catch (RuleViolation e) {
            check(e.getMessage().equals(message), "Unexpected rejection: " + e.getMessage());
            return;
        }
        throw new AssertionError("Expected rejection: " + message);
    }
    private static final String NOT_FOUND = "مورد یافت نشد";
    private static final String LOGIN = "ابتدا وارد حساب شوید.";
    private void authentication() {
        rejected(() -> manager.register(" ", "password123"), "نام کاربری و رمز حداقل ۸ نویسه‌ای لازم است.");
        rejected(() -> manager.register("a", "1234567"), "نام کاربری و رمز حداقل ۸ نویسه‌ای لازم است.");
        manager.register("  parpar  ", "password123");
        User u = users.findByUsername("parpar").orElseThrow();
        check(!u.passwordHash().contains("password123"), "No plaintext password");
        check(u.passwordHash().split(":").length == 3, "Salted hash format");
        rejected(() -> manager.register("parpar", "password123"), "نام کاربری تکراری است.");
        rejected(() -> manager.login("parpar", "wrong"), "نام کاربری یا رمز عبور نادرست است.");
        check(!manager.loggedIn(), "Failed login stays guest");
        rejected(() -> manager.createList("x"), LOGIN);
        rejected(() -> manager.listSummaries(), LOGIN);
        rejected(() -> manager.deleteList(1), LOGIN);
        rejected(() -> manager.addTask(1, "x", Priority.LOW, null), LOGIN);
        rejected(() -> manager.tasksInList(1), LOGIN);
        rejected(() -> manager.editTask(1, "x", Priority.LOW, null), LOGIN);
        rejected(() -> manager.setCompleted(1, true), LOGIN);
        rejected(() -> manager.deleteTask(1, true), LOGIN);
        rejected(() -> manager.overdue(), LOGIN);
        manager.login(" parpar ", "password123");
        check(manager.loggedIn(), "Login");
    }
    private void listsAndTasks() {
        check(manager.listSummaries().isEmpty(), "Empty lists");
        rejected(() -> manager.createList(" "), "نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        rejected(() -> manager.createList("a".repeat(41)), "نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        TaskList list = manager.createList(" Study ");
        check(list.name().equals("Study"), "List trim");
        rejected(() -> manager.createList("Study"), "نام فهرست تکراری است.");
        check(manager.listSummaries().get(0).remaining() == 0, "Empty list count");
        check(manager.tasksInList(list.id()).isEmpty(), "Empty task list");
        LocalDate today = LocalDate.now(CLOCK);
        rejected(() -> manager.addTask(list.id(), " ", Priority.LOW, null), "عنوان باید بین ۱ تا ۸۰ نویسه باشد.");
        rejected(() -> manager.addTask(list.id(), "a".repeat(81), Priority.LOW, null), "عنوان باید بین ۱ تا ۸۰ نویسه باشد.");
        rejected(() -> manager.addTask(list.id(), "x", null, null), "اولویت نامعتبر است.");
        rejected(() -> manager.addTask(list.id(), "x", Priority.LOW, today.minusDays(1)), "مهلت باید امروز یا بعد از آن باشد.");
        Task first = manager.addTask(list.id(), " Read ", Priority.HIGH, today);
        Task second = manager.addTask(list.id(), "Read", Priority.LOW, null);
        check(first.id() != second.id() && first.title().equals("Read"), "Unique IDs and duplicate titles");
        check(!first.completed() && second.due() == null, "Initial state");
        check(manager.listSummaries().get(0).remaining() == 2, "Remaining count");
        rejected(() -> manager.deleteList(list.id()), "فهرست دارای کار است و حذف نمی‌شود.");
        rejected(() -> manager.editTask(first.id(), "Changed", Priority.LOW, today.minusDays(1)), "مهلت باید امروز یا بعد از آن باشد.");
        check(manager.tasksInList(list.id()).get(0).equals(first), "Invalid edit atomic");
        Task updated = manager.editTask(first.id(), "Updated", Priority.MEDIUM, null);
        check(updated.due() == null && updated.title().equals("Updated"), "Edit and clear deadline");
        manager.setCompleted(first.id(), true);
        check(manager.listSummaries().get(0).remaining() == 1, "Count after completion");
        rejected(() -> manager.setCompleted(first.id(), true), "وضعیت کار تغییری نکرده است.");
        rejected(() -> manager.editTask(first.id(), "x", Priority.LOW, null), "کار انجام‌شده قابل ویرایش نیست.");
        manager.setCompleted(first.id(), false);
        check(manager.listSummaries().get(0).remaining() == 2, "Reopen");
        check(!manager.deleteTask(first.id(), false), "Cancel delete");
        check(manager.tasksInList(list.id()).size() == 2, "Cancel unchanged");
        manager.setCompleted(first.id(), true);
        check(manager.deleteTask(first.id(), true), "Delete completed task");
        check(manager.deleteTask(second.id(), true), "Delete pending task");
        manager.deleteList(list.id());
        check(manager.listSummaries().isEmpty(), "Delete empty list");
    }
    private void ownership() {
        TaskList privateList = manager.createList("Private");
        Task privateTask = manager.addTask(privateList.id(), "Secret", Priority.HIGH, null);
        manager.logout();
        rejected(() -> manager.tasksInList(privateList.id()), LOGIN);
        manager.register("other", "password456");
        manager.login("other", "password456");
        check(manager.listSummaries().isEmpty(), "No foreign lists");
        rejected(() -> manager.tasksInList(privateList.id()), NOT_FOUND);
        rejected(() -> manager.deleteList(privateList.id()), NOT_FOUND);
        rejected(() -> manager.addTask(privateList.id(), "x", Priority.LOW, null), NOT_FOUND);
        rejected(() -> manager.editTask(privateTask.id(), "x", Priority.LOW, null), NOT_FOUND);
        rejected(() -> manager.setCompleted(privateTask.id(), true), NOT_FOUND);
        rejected(() -> manager.deleteTask(privateTask.id(), true), NOT_FOUND);
        rejected(() -> manager.deleteTask(99999, true), NOT_FOUND);
        check(tasks.findById(privateTask.id()).orElseThrow().equals(privateTask), "Foreign task unchanged");
        manager.logout();
        manager.login("parpar", "password123");
    }
    private void overdue() {
        TaskList list = manager.createList("Dates");
        Task a = manager.addTask(list.id(), "A", Priority.LOW, null);
        // Simulate tasks created on earlier days by storing historical fixture dates.
        LocalDate today = LocalDate.now(CLOCK);
        tasks.save(new Task(a.id(), list.id(), "A", Priority.LOW, today.minusDays(2), false));
        Task b = manager.addTask(list.id(), "B", Priority.HIGH, null);
        tasks.save(new Task(b.id(), list.id(), "B", Priority.HIGH, today.minusDays(4), false));
        Task c = manager.addTask(list.id(), "C", Priority.LOW, null);
        tasks.save(new Task(c.id(), list.id(), "C", Priority.LOW, today.minusDays(2), false));
        Task d = manager.addTask(list.id(), "D", Priority.LOW, today);
        Task e = manager.addTask(list.id(), "E", Priority.LOW, null);
        tasks.save(new Task(e.id(), list.id(), "E", Priority.LOW, today.minusDays(5), true));
        var overdue = manager.overdue();
        check(overdue.size() == 3, "Only incomplete past dates");
        check(overdue.get(0).task().id() == b.id(), "Oldest first");
        check(overdue.get(1).task().id() == a.id() && overdue.get(2).task().id() == c.id(), "ID tie break");
        check(overdue.get(0).listName().equals("Dates"), "List name included");
        check(d.due().equals(today), "Today is not overdue");
        manager.setCompleted(a.id(), true);
        manager.setCompleted(c.id(), true);
        manager.setCompleted(b.id(), true);
        rejected(() -> manager.deleteList(list.id()), "فهرست دارای کار است و حذف نمی‌شود.");
    }
    private void repositoryFailure() {
        UserRepository failing = new UserRepository() {
            public long nextId() { throw new DataAccessException("failure"); }
            public Optional<User> findByUsername(String name) { throw new DataAccessException("failure"); }
            public void save(User user) { throw new DataAccessException("failure"); }
        };
        try {
            new AuthService(failing, new PasswordHasher()).login("x", "password123");
            throw new AssertionError("Expected data access failure");
        } catch (DataAccessException expected) {
            check(true, "Failure distinct from empty result");
        }
        check(users.findByUsername("missing").isEmpty(), "Missing returns empty");
    }
    private void cli() throws IOException {
        byte[] input = Files.readAllBytes(Path.of("scripts/smoke-input.txt"));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        var u = new MemoryUsers();
        var l = new MemoryLists();
        var t = new MemoryTasks();
        var a = new AuthService(u, new PasswordHasher());
        var ls = new ListService(a, l, t);
        var m = new TaskManager(a, ls, new TaskService(ls, t, CLOCK));
        new ConsoleApp(m, new ByteArrayInputStream(input), new PrintStream(output, true, StandardCharsets.UTF_8)).run();
        String actual = output.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        String baseline = Files.readString(Path.of("docs/evidence/initial-cli.txt")).replace("\r\n", "\n");
        check(actual.equals(baseline), "CLI output matches initial version");
        check(Files.readString(Path.of("docs/evidence/layered-cli.txt")).replace("\r\n", "\n").equals(baseline),
            "Recorded outputs match");
        String initial = Files.readString(Path.of("docs/evidence/initial-behavior.txt"));
        String layered = Files.readString(Path.of("docs/evidence/layered-behavior.txt"));
        check(initial.replace("\r\n", "\n").equals(layered.replace("\r\n", "\n")), "Extended recorded outputs match");
        var u2 = new MemoryUsers();
        var l2 = new MemoryLists();
        var t2 = new MemoryTasks();
        var a2 = new AuthService(u2, new PasswordHasher());
        var ls2 = new ListService(a2, l2, t2);
        var m2 = new TaskManager(a2, ls2, new TaskService(ls2, t2, CLOCK));
        ByteArrayOutputStream extended = new ByteArrayOutputStream();
        new ConsoleApp(m2, Files.newInputStream(Path.of("scripts/behavior-input.txt")),
            new PrintStream(extended, true, StandardCharsets.UTF_8)).run();
        check(extended.toString(StandardCharsets.UTF_8).replace("\r\n", "\n")
            .equals(initial.replace("\r\n", "\n")), "Extended CLI matches initial version");
    }
    public static void main(String[] args) throws Exception {
        var test = new AcceptanceTest();
        test.authentication();
        test.listsAndTasks();
        test.ownership();
        test.overdue();
        test.repositoryFailure();
        test.cli();
        System.out.println("PASS " + checks + " checks");
    }
}
