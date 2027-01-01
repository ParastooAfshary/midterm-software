package dailytasks.memory;

import dailytasks.model.TaskList;
import dailytasks.repository.ListRepository;
import java.util.*;

public final class MemoryLists implements ListRepository {
    private final Map<Long, TaskList> data = new LinkedHashMap<>();
    private long sequence = 1;
    public long nextId() { return sequence++; }
    public Optional<TaskList> findById(long id) { return Optional.ofNullable(data.get(id)); }
    public List<TaskList> findByOwner(long owner) {
        return data.values().stream().filter(l -> l.ownerId() == owner).toList();
    }
    public void save(TaskList list) { data.put(list.id(), list); }
    public void delete(long id) { data.remove(id); }
}
