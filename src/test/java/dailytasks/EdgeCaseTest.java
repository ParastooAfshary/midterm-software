package dailytasks;

import dailytasks.memory.*;
import dailytasks.model.*;
import dailytasks.repository.*;
import dailytasks.service.*;
import java.time.*;
import java.util.*;

public final class EdgeCaseTest {
    private static int checks;
    private static void check(boolean value, String label) {
        checks++;
        if (!value) throw new AssertionError(label);
    }
    private static void reject(Runnable action, String message) {
        try { action.run(); }
        catch (RuleViolation e) { check(e.getMessage().equals(message), "Unexpected error"); return; }
        throw new AssertionError("Expected rejection");
    }
    private static final class MutableClock extends Clock {
        private Instant instant = Instant.parse("2026-01-01T12:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(instant, zone); }
        public Instant instant() { return instant; }
        void advanceDays(long days) { instant = instant.plus(Duration.ofDays(days)); }
    }
    public static void main(String[] args) {
        var clock = new MutableClock();
        var users = new MemoryUsers();
        var lists = new MemoryLists();
        var tasks = new MemoryTasks();
        var auth = new AuthService(users, new PasswordHasher());
        var ls = new ListService(auth, lists, tasks);
        var ts = new TaskService(ls, tasks, clock);
        auth.register("owner", "password123");
        auth.register("other", "password456");
        auth.login("owner", "password123");
        var a = ls.create("a".repeat(40));
        var b = ls.create("Second");
        reject(() -> ls.create("a".repeat(41)), "نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        var today = LocalDate.now(clock);
        var first = ts.add(a.id(), "😀".repeat(80), Priority.LOW, today);
        reject(() -> ts.add(a.id(), "😀".repeat(81), Priority.LOW, today), "عنوان باید بین ۱ تا ۸۰ نویسه باشد.");
        var second = ts.add(b.id(), "second", Priority.HIGH, today);
        var third = ts.add(b.id(), "third", Priority.MEDIUM, today.plusDays(1));
        var noDate = ts.add(a.id(), "no date", Priority.LOW, null);
        check(ts.overdue().isEmpty(), "Today is not overdue");
        clock.advanceDays(2);
        var overdue = ts.overdue();
        check(overdue.size() == 3, "Only dated pending tasks");
        check(overdue.get(0).task().id() == first.id() && overdue.get(1).task().id() == second.id(), "Cross-list ID tie order");
        check(overdue.get(2).task().id() == third.id(), "Date order");
        check(overdue.get(0).listName().equals(a.name()) && overdue.get(1).listName().equals(b.name()), "List names");
        ts.setCompleted(second.id(), true);
        check(ts.overdue().size() == 2, "Completed excluded");
        ts.setCompleted(second.id(), false);
        check(ts.overdue().size() == 3, "Reopened included");
        reject(() -> ts.edit(first.id(), "changed", Priority.HIGH, today), "مهلت باید امروز یا بعد از آن باشد.");
        check(tasks.findById(first.id()).orElseThrow().equals(first), "Failed edit leaves all fields unchanged");
        ts.edit(first.id(), first.title(), Priority.HIGH, null);
        check(ts.overdue().size() == 2, "Cleared deadline excluded");
        auth.logout();
        auth.login("other", "password456");
        var own = ls.create("Second");
        check(own.id() != b.id(), "List name uniqueness is per owner");
        check(ts.overdue().isEmpty(), "Foreign overdue hidden");
        reject(() -> ts.inList(a.id()), "مورد یافت نشد");
        reject(() -> ts.delete(noDate.id(), false), "مورد یافت نشد");
        reject(() -> ls.delete(b.id()), "مورد یافت نشد");
        check(tasks.findById(noDate.id()).isPresent(), "Foreign task unchanged");
        auth.logout();
        reject(() -> ts.overdue(), "ابتدا وارد حساب شوید.");
        System.out.println("PASS " + checks + " edge checks");
    }
}
