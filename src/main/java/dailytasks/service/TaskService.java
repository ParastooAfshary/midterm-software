package dailytasks.service;

import dailytasks.model.*;
import dailytasks.repository.TaskRepository;
import java.time.*;
import java.util.*;

public final class TaskService {
    private final ListService lists;
    private final TaskRepository tasks;
    private final Clock clock;

    public TaskService(ListService lists, TaskRepository tasks, Clock clock) {
        this.lists = lists;
        this.tasks = tasks;
        this.clock = clock;
    }
    private Task requireOwned(long id) {
        // Checking the session first keeps missing and foreign identifiers indistinguishable.
        lists.ownedLists();
        Task task = tasks.findById(id).orElseThrow(() -> new RuleViolation("مورد یافت نشد"));
        lists.requireOwned(task.listId());
        return task;
    }
    private String validate(String title, Priority priority, LocalDate due) {
        String value = TextRules.clean(title);
        if (value.isEmpty() || TextRules.length(value) > 80)
            throw new RuleViolation("عنوان باید بین ۱ تا ۸۰ نویسه باشد.");
        if (priority == null) throw new RuleViolation("اولویت نامعتبر است.");
        if (due != null && due.isBefore(LocalDate.now(clock)))
            throw new RuleViolation("مهلت باید امروز یا بعد از آن باشد.");
        return value;
    }
    public Task add(long listId, String title, Priority priority, LocalDate due) {
        lists.requireOwned(listId);
        String value = validate(title, priority, due);
        Task task = new Task(tasks.nextId(), listId, value, priority, due, false);
        tasks.save(task);
        return task;
    }
    public List<Task> inList(long id) {
        lists.requireOwned(id);
        return tasks.findByList(id);
    }
    public Task edit(long id, String title, Priority priority, LocalDate due) {
        Task old = requireOwned(id);
        if (old.completed()) throw new RuleViolation("کار انجام‌شده قابل ویرایش نیست.");
        String value = validate(title, priority, due);
        Task updated = new Task(id, old.listId(), value, priority, due, false);
        tasks.save(updated);
        return updated;
    }
    public void setCompleted(long id, boolean completed) {
        Task old = requireOwned(id);
        if (old.completed() == completed) throw new RuleViolation("وضعیت کار تغییری نکرده است.");
        tasks.save(new Task(id, old.listId(), old.title(), old.priority(), old.due(), completed));
    }
    public boolean delete(long id, boolean confirmed) {
        requireOwned(id);
        if (!confirmed) return false;
        tasks.delete(id);
        return true;
    }
    public record Overdue(Task task, String listName) {}
    public List<Overdue> overdue() {
        LocalDate today = LocalDate.now(clock);
        return lists.ownedLists().stream()
            .flatMap(l -> tasks.findByList(l.id()).stream()
                .filter(t -> !t.completed() && t.due() != null && t.due().isBefore(today))
                .map(t -> new Overdue(t, l.name())))
            .sorted(Comparator.comparing((Overdue o) -> o.task().due())
                .thenComparingLong(o -> o.task().id())).toList();
    }
}
