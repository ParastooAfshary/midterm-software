package dailytasks.repository;

import dailytasks.model.TaskList;
import java.util.List;
import java.util.Optional;

public interface ListRepository {
    long nextId();
    Optional<TaskList> findById(long id);
    List<TaskList> findByOwner(long ownerId);
    void save(TaskList list);
    void delete(long id);
}
