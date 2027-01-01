package dailytasks.service;

import dailytasks.model.*;
import java.time.LocalDate;
import java.util.List;

/** Console-facing facade. Business rules live in the individual services. */
public final class TaskManager {
    private final AuthService auth;
    private final ListService lists;
    private final TaskService tasks;
    public TaskManager(AuthService auth, ListService lists, TaskService tasks) {
        this.auth = auth;
        this.lists = lists;
        this.tasks = tasks;
    }
    public void register(String n, String p) { auth.register(n, p); }
    public void login(String n, String p) { auth.login(n, p); }
    public void logout() { auth.logout(); }
    public boolean loggedIn() { return auth.loggedIn(); }
    public TaskList createList(String n) { return lists.create(n); }
    public List<ListService.Summary> listSummaries() { return lists.summaries(); }
    public void deleteList(long id) { lists.delete(id); }
    public Task addTask(long id, String t, Priority p, LocalDate d) { return tasks.add(id, t, p, d); }
    public List<Task> tasksInList(long id) { return tasks.inList(id); }
    public Task editTask(long id, String t, Priority p, LocalDate d) { return tasks.edit(id, t, p, d); }
    public void setCompleted(long id, boolean c) { tasks.setCompleted(id, c); }
    public boolean deleteTask(long id, boolean c) { return tasks.delete(id, c); }
    public List<TaskService.Overdue> overdue() { return tasks.overdue(); }
}
