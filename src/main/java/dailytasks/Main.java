package dailytasks;

import dailytasks.cli.ConsoleApp;
import dailytasks.service.TaskManager;
import java.time.Clock;

public class Main {
    public static void main(String[] args) {
        new ConsoleApp(new TaskManager(Clock.systemDefaultZone()), System.in, System.out).run();
    }
}
