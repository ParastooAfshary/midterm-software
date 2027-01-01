package dailytasks.service;

import dailytasks.model.TaskList;
import dailytasks.repository.*;
import java.util.List;

public final class ListService {
    private final AuthService auth;
    private final ListRepository lists;
    private final TaskRepository tasks;

    public ListService(AuthService auth, ListRepository lists, TaskRepository tasks) {
        this.auth = auth;
        this.lists = lists;
        this.tasks = tasks;
    }
    public TaskList requireOwned(long id) {
        long owner = auth.requireUser();
        return lists.findById(id).filter(l -> l.ownerId() == owner)
            .orElseThrow(() -> new RuleViolation("مورد یافت نشد"));
    }
    public TaskList create(String name) {
        long owner = auth.requireUser();
        String value = TextRules.clean(name);
        if (value.isEmpty() || TextRules.length(value) > 40)
            throw new RuleViolation("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        if (lists.findByOwner(owner).stream().anyMatch(l -> l.name().equals(value)))
            throw new RuleViolation("نام فهرست تکراری است.");
        TaskList list = new TaskList(lists.nextId(), owner, value);
        lists.save(list);
        return list;
    }
    public record Summary(long id, String name, long remaining) {}
    public List<Summary> summaries() {
        return lists.findByOwner(auth.requireUser()).stream()
            .map(l -> new Summary(l.id(), l.name(), tasks.findByList(l.id()).stream()
                .filter(t -> !t.completed()).count())).toList();
    }
    public List<TaskList> ownedLists() { return lists.findByOwner(auth.requireUser()); }
    public void delete(long id) {
        requireOwned(id);
        if (!tasks.findByList(id).isEmpty())
            throw new RuleViolation("فهرست دارای کار است و حذف نمی‌شود.");
        lists.delete(id);
    }
}
