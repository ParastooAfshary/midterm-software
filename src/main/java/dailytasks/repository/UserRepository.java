package dailytasks.repository;

import dailytasks.model.User;
import java.util.Optional;

public interface UserRepository {
    long nextId();
    Optional<User> findByUsername(String username);
    void save(User user);
}
