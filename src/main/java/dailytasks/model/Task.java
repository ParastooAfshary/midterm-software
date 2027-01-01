package dailytasks.model;

import java.time.LocalDate;

public record Task(long id, long listId, String title, Priority priority, LocalDate due, boolean completed) {}
