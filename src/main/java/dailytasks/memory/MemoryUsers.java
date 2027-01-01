package dailytasks.memory;

import dailytasks.model.User;
import dailytasks.repository.UserRepository;
import java.util.*;

public final class MemoryUsers implements UserRepository {
    private final Map<Long, User> data = new LinkedHashMap<>();
    private long sequence = 1;
    public long nextId() { return sequence++; }
    public Optional<User> findByUsername(String name) {
        return data.values().stream().filter(u -> u.username().equals(name)).findFirst();
    }
    public void save(User user) { data.put(user.id(), user); }
}
