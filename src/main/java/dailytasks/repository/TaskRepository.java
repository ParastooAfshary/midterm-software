package dailytasks.repository;

import dailytasks.model.Task;
import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    long nextId();
    Optional<Task> findById(long id);
    List<Task> findByList(long listId);
    void save(Task task);
    void delete(long id);
}
