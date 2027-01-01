package dailytasks.memory;

import dailytasks.model.Task;
import dailytasks.repository.TaskRepository;
import java.util.*;

public final class MemoryTasks implements TaskRepository {
    private final Map<Long, Task> data = new LinkedHashMap<>();
    private long sequence = 1;
    public long nextId() { return sequence++; }
    public Optional<Task> findById(long id) { return Optional.ofNullable(data.get(id)); }
    public List<Task> findByList(long id) {
        return data.values().stream().filter(t -> t.listId() == id).toList();
    }
    public void save(Task task) { data.put(task.id(), task); }
    public void delete(long id) { data.remove(id); }
}
