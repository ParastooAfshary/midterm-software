package dailytasks.cli;

import dailytasks.model.*;
import dailytasks.service.*;
import dailytasks.repository.DataAccessException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class ConsoleApp {
    private final TaskManager manager;
    private final BufferedReader input;
    private final PrintStream out;

    public ConsoleApp(TaskManager manager, InputStream input, PrintStream out) {
        this.manager = manager;
        this.input = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        this.out = out;
    }

    private static class End extends RuntimeException {}
    private String read(String prompt) {
        out.println(prompt);
        try {
            String line = input.readLine();
            if (line == null) throw new End();
            return line;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
    private long id() {
        try {
            long value = Long.parseLong(read("شناسه را وارد کنید.").trim());
            if (value < 1) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            throw new RuleViolation("شناسه نامعتبر است.");
        }
    }
    private Priority priority() {
        return switch (read("اولویت را وارد کنید. 1 کم 2 متوسط 3 زیاد").trim()) {
            case "1" -> Priority.LOW;
            case "2" -> Priority.MEDIUM;
            case "3" -> Priority.HIGH;
            default -> throw new RuleViolation("اولویت نامعتبر است.");
        };
    }
    private LocalDate due() {
        String value = read("مهلت میلادی به شکل YYYY-MM-DD. برای بدون مهلت خالی بگذارید.").trim();
        if (value.isEmpty()) return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new RuleViolation("تاریخ معتبر نیست.");
        }
    }
    private String priorityName(Priority p) {
        return switch (p) {
            case LOW -> "کم";
            case MEDIUM -> "متوسط";
            case HIGH -> "زیاد";
        };
    }
    private void printTask(Task t) {
        out.println("شناسه " + t.id() + " . عنوان " + t.title() + " . اولویت " + priorityName(t.priority())
            + " . مهلت " + (t.due() == null ? "بدون مهلت" : t.due())
            + " . وضعیت " + (t.completed() ? "انجام‌شده" : "انجام‌نشده"));
    }
    private void menu() {
        if (!manager.loggedIn()) {
            out.println("1 ثبت‌نام . 2 ورود . 0 پایان");
        } else {
            out.println("3 خروج از حساب . 4 ایجاد فهرست . 5 مشاهده فهرست‌ها . 6 حذف فهرست");
            out.println("7 افزودن کار . 8 مشاهده کارها . 9 ویرایش کار . 10 تغییر وضعیت");
            out.println("11 حذف کار . 12 کارهای عقب‌افتاده . 0 پایان");
        }
    }
    public void run() {
        try {
            while (true) {
                menu();
                String command = read("گزینه را وارد کنید.").trim();
                if (command.equals("0")) return;
                try {
                    switch (command) {
                        case "1" -> {
                            if (manager.loggedIn()) throw new RuleViolation("ابتدا از حساب خارج شوید.");
                            String name = read("نام کاربری");
                            manager.register(name, read("رمز عبور"));
                            out.println("ثبت‌نام انجام شد.");
                        }
                        case "2" -> {
                            if (manager.loggedIn()) throw new RuleViolation("ابتدا از حساب خارج شوید.");
                            String name = read("نام کاربری");
                            manager.login(name, read("رمز عبور"));
                            out.println("ورود انجام شد.");
                        }
                        case "3" -> { manager.logout(); out.println("از حساب خارج شدید."); }
                        case "4" -> { manager.createList(read("نام فهرست")); out.println("فهرست ایجاد شد."); }
                        case "5" -> {
                            var lists = manager.listSummaries();
                            if (lists.isEmpty()) out.println("فهرستی ندارید.");
                            for (var l : lists) out.println("شناسه " + l.id() + " . نام " + l.name() + " . باقی‌مانده " + l.remaining());
                        }
                        case "6" -> { manager.deleteList(id()); out.println("فهرست حذف شد."); }
                        case "7" -> {
                            long list = id();
                            String title = read("عنوان کار");
                            Priority p = priority();
                            Task task = manager.addTask(list, title, p, due());
                            out.println("کار ایجاد شد. شناسه " + task.id());
                        }
                        case "8" -> {
                            var tasks = manager.tasksInList(id());
                            if (tasks.isEmpty()) out.println("این فهرست خالی است.");
                            tasks.forEach(this::printTask);
                        }
                        case "9" -> {
                            long task = id();
                            String title = read("عنوان جدید");
                            Priority p = priority();
                            manager.editTask(task, title, p, due());
                            out.println("کار ویرایش شد.");
                        }
                        case "10" -> {
                            long task = id();
                            String state = read("وضعیت جدید را وارد کنید. 1 انجام‌شده 0 انجام‌نشده").trim();
                            if (!state.equals("1") && !state.equals("0")) throw new RuleViolation("وضعیت نامعتبر است.");
                            manager.setCompleted(task, state.equals("1"));
                            out.println("وضعیت تغییر کرد.");
                        }
                        case "11" -> {
                            long task = id();
                            String answer = read("حذف تأیید می‌شود؟ 1 بله 0 خیر").trim();
                            if (!answer.equals("1") && !answer.equals("0")) throw new RuleViolation("پاسخ نامعتبر است.");
                            out.println(manager.deleteTask(task, answer.equals("1")) ? "کار حذف شد." : "حذف لغو شد.");
                        }
                        case "12" -> {
                            var overdue = manager.overdue();
                            if (overdue.isEmpty()) out.println("کار عقب‌افتاده‌ای ندارید.");
                            for (var item : overdue) {
                                out.println("فهرست " + item.listName());
                                printTask(item.task());
                            }
                        }
                        default -> out.println("گزینه نامعتبر است.");
                    }
                } catch (RuleViolation e) {
                    out.println(e.getMessage());
                } catch (DataAccessException e) {
                    out.println("خطا در دسترسی به داده‌ها.");
                }
            }
        } catch (End e) {
            out.println("برنامه پایان یافت.");
        }
    }
}
