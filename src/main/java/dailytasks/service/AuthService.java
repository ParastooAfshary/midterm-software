package dailytasks.service;

import dailytasks.model.User;
import dailytasks.repository.UserRepository;

public final class AuthService {
    private final UserRepository users;
    private final PasswordHasher hasher;
    private Long session;

    public AuthService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }
    public void register(String username, String password) {
        String name = TextRules.clean(username);
        if (name.isEmpty() || password == null || TextRules.length(password) < 8)
            throw new RuleViolation("نام کاربری و رمز حداقل ۸ نویسه‌ای لازم است.");
        if (users.findByUsername(name).isPresent())
            throw new RuleViolation("نام کاربری تکراری است.");
        String hash = hasher.hash(password);
        users.save(new User(users.nextId(), name, hash));
    }
    public void login(String username, String password) {
        session = null;
        User user = users.findByUsername(TextRules.clean(username)).orElse(null);
        if (user == null || password == null || !hasher.matches(password, user.passwordHash()))
            throw new RuleViolation("نام کاربری یا رمز عبور نادرست است.");
        session = user.id();
    }
    public void logout() { session = null; }
    public boolean loggedIn() { return session != null; }
    public long requireUser() {
        if (session == null) throw new RuleViolation("ابتدا وارد حساب شوید.");
        return session;
    }
}
