# قراردادهای مخزن

مخزن‌های حافظه‌ای برای اجرای تک‌نخی برنامه طراحی شده‌اند. شناسه‌ها در هر مخزن مستقل هستند. قواعد مالکیت و اعتبارسنجی در سرویس بررسی می‌شوند.

## UserRepository

```java
long nextId();
Optional<User> findByUsername(String username);
void save(User user);
```

nextId شناسه بعدی را تولید می‌کند. findByUsername نام دقیق را جست‌وجو می‌کند و در نبود نتیجه Optional.empty برمی‌گرداند. save رکورد را بر اساس شناسه ثبت یا جایگزین می‌کند. بررسی یکتایی نام بر عهده AuthService است.

## ListRepository

```java
long nextId();
Optional<TaskList> findById(long id);
List<TaskList> findByOwner(long ownerId);
void save(TaskList list);
void delete(long id);
```

findById فهرست یا Optional.empty را برمی‌گرداند. findByOwner فقط فهرست‌های مالک مشخص‌شده را برمی‌گرداند و در نبود نتیجه فهرست خالی می‌دهد. save رکورد را ثبت یا جایگزین می‌کند. delete شناسه را حذف می‌کند و در پیاده‌سازی حافظه‌ای برای شناسه ناموجود اثری ندارد. بررسی مالکیت و خالی بودن فهرست پیش از حذف بر عهده ListService است.

## TaskRepository

```java
long nextId();
Optional<Task> findById(long id);
List<Task> findByList(long listId);
void save(Task task);
void delete(long id);
```

findById نتیجه اختیاری و findByList همه کارهای فهرست را برمی‌گرداند. save رکورد را ثبت یا جایگزین می‌کند. delete شناسه را حذف می‌کند. تأیید حذف و بررسی مالکیت بر عهده TaskService است.

## خطا و نتیجه خالی

نبود نتیجه خطا نیست و با Optional.empty یا فهرست خالی مشخص می‌شود. خطای زیرساختی با DataAccessException گزارش می‌شود. خطای قواعد دامنه از نوع RuleViolation است. شناسه ناموجود و شناسه متعلق به کاربر دیگر پیام یکسان دارند.
