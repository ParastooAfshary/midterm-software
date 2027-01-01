# انتشار مرحله‌ای در GitHub

من در این پروژه تاریخچه محلی و شاخه‌های مرحله‌ای را آماده کردم.
من برای ثبت Pull Request واقعی به حساب GitHub و یک مخزن شخصی نیاز دارم.
من برای حفظ مسیر ادغام مرحله‌ای در یک مخزن آنلاین تازه از روش زیر استفاده می‌کنم.
من مخزن آنلاین را بدون README و بدون فایل اولیه می‌سازم.
من پیش از اجرای دستورها در پوشه پروژه قرار می‌گیرم.

## آغاز در PowerShell

من نشانی واقعی مخزن را به جای نشانی نمونه قرار می‌دهم.

```powershell
git remote add origin https://github.com/USERNAME/REPOSITORY.git
$root = git rev-list --max-parents=0 main
git push origin "${root}:refs/heads/main"
git push origin "${root}:refs/heads/develop"
```

من در این مرحله فقط نسخه آغازین را در دو شاخه آنلاین قرار می‌دهم.
من هنوز شاخه develop محلی را روی شاخه آنلاین نمی‌فرستم.
من برای هر مرحله شاخه زیر را جداگانه منتشر می‌کنم.

## طراحی دامنه

```powershell
git push origin feature/domain-design
```

من ابتدا درخواست ادغام feature/domain-design در develop را باز می‌کنم.
من پس از ادغام به مرحله اول می‌روم.

## مرحله اول

```powershell
git push origin feature/initial-app
```

من در GitHub درخواست ادغام feature/initial-app در develop را باز می‌کنم.
من پس از بررسی تغییرات گزینه Create a merge commit را انتخاب می‌کنم.
من پس از ادغام به مرحله بعد می‌روم.

## مرحله دوم

```powershell
git push origin feature/layered-architecture
```

من درخواست ادغام این شاخه در develop را باز می‌کنم.
من پس از ادغام به مرحله بعد می‌روم.

## مرحله سوم

```powershell
git push origin feature/acceptance-tests
```

من درخواست ادغام این شاخه در develop را باز می‌کنم.
من پس از ادغام به مرحله بعد می‌روم.

## مرحله چهارم

```powershell
git push origin feature/uml-diagrams
```

من درخواست ادغام این شاخه در develop را باز می‌کنم.
من پس از ادغام به مرحله بعد می‌روم.

## مرحله پنجم

```powershell
git push origin feature/delivery-guide
```

من درخواست ادغام این شاخه در develop را باز می‌کنم.
من برای اصلاح نشانه‌های UML شاخه زیر را هم منتشر می‌کنم.

```powershell
git push origin fix/uml-notation
```

من درخواست ادغام fix/uml-notation در develop را باز می‌کنم.
من پس از ادغام درخواست نهایی develop به main را در GitHub باز می‌کنم.
من برای جلوگیری از اختلاف تاریخچه از روش merge commit استفاده می‌کنم.
من پس از پایان انتشار می‌توانم مخزن آنلاین را در پوشه تازه clone کنم.
من در این پوشه تازه فایل‌های نهایی و تاریخچه آنلاین را بررسی می‌کنم.
من در صورت ادامه کار از همین clone تازه استفاده می‌کنم.

## نکته

من شاخه feature/domain-design را برای مستند طراحی دامنه نگه داشتم.
این شاخه مستند نقش‌ها و موجودیت‌ها و قواعد دامنه را دارد.
من نمودارهای نهایی را در feature/uml-diagrams ثبت کردم.
من در این مرحله درخواست ادغام طراحی دامنه را ثبت می‌کنم.
من در صورت انتشار مرحله‌ای دستور git push origin --all را پیش از پایان درخواست‌ها اجرا نمی‌کنم.
