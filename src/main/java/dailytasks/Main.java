package dailytasks;

import dailytasks.cli.ConsoleApp;
import dailytasks.memory.*;
import dailytasks.service.*;
import java.time.Clock;

public class Main {
    public static void main(String[] args) {
        Clock clock = Clock.systemDefaultZone();
        var users = new MemoryUsers();
        var lists = new MemoryLists();
        var tasks = new MemoryTasks();
        var authService = new AuthService(users, new PasswordHasher());
        var listService = new ListService(authService, lists, tasks);
        var taskService = new TaskService(listService, tasks, clock);
        var manager = new TaskManager(authService, listService, taskService);
        new ConsoleApp(manager, System.in, System.out).run();
    }
}
