---
id: m01-w01-d04
title: "Day 4 — Class Loading: Loading، Linking، Initialization و ClassLoaderها"
kind: CORE
status: VALIDATED
statusNote: "منابع خوانده و کد اجرا شده؛ هنوز بازبینی انسانی نشده"
difficulty: 3
minutes: 60
topics: [java.class-loading]
code: [code/LoaderDemo.java]
references:
  - {title: "JVMS SE 25, Chapter 5 — Loading, Linking, and Initializing", url: https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-5.html}
  - {title: "JLS SE 25, §12.4.1 When Initialization Occurs", url: https://docs.oracle.com/javase/specs/jls/se25/html/jls-12.html}
  - {title: "java.lang.ClassLoader Javadoc (JDK 25)", url: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ClassLoader.html}
  - {title: "The java Command (-Xlog:class+load)", url: https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html}
---
# Day 4 — Class Loading: Loading، Linking، Initialization و ClassLoaderها

**ماه ۱ · هفته ۱ · روز ۴** · سختی: ۳ از ۵ · زمان: ۶۰ دقیقه · Competency: Java، CS، Spring Boot

| Review | Lesson | Practice | Exercise | Quiz | Journal |
|---|---|---|---|---|---|
| ۵ | ۲۰ | ۱۵ | ۱۰ | ۵ | ۵ |

---

## ۰. Review (۵ دقیقه)
1. weak generational hypothesis را در یک جمله بگو.
2. collector پیش‌فرض JDK 25 روی سرور کدام است و هدف pause پیش‌فرضش چقدر است؟
3. Run-time constant pool کجا نگه داشته می‌شود و چه چیزی دارد؟ (Day 1)

<details><summary>جواب‌ها</summary>

1. بیشتر objectها عمر کوتاه دارند.
2. G1، با `MaxGCPauseMillis=200`.
3. در Method Area، برای هر class یکی. ثابت‌ها و symbolic referenceها به متدها و fieldها را نگه می‌دارد که در run-time resolve می‌شوند.
</details>

## ۱. اهداف یادگیری
- سه مرحله‌ی **Loading → Linking (Verification، Preparation، Resolution) → Initialization** را طبق JVMS فصل ۵ توضیح بدهی.
- بدانی initialization **دقیقاً کی** اتفاق می‌افتد (JLS §12.4.1) و چرا یک constant باعث initialization نمی‌شود.
- سه built-in class loader (Bootstrap، Platform، System/Application) و **delegation model** را توضیح بدهی.
- بفهمی چرا **هویت class = (binary name، defining loader)** است و چطور به `ClassCastException`های عجیب می‌رسد.

## ۲. چرا مهم است؟
- خطاهای `ClassNotFoundException`، `NoClassDefFoundError`، `LinkageError` و `ClassCastException: X cannot be cast to X` در production معمولاً از class loading می‌آیند: dependency تکراری، shading، plugin system، hot reload در dev.
- static initializerهای سنگین یا دارای side effect روی startup time و رفتار تست اثر دارند.
- Day 1 دیدی leak در ClassLoader منجر به `OutOfMemoryError: Metaspace` می‌شود. امروز مکانیزم آن را می‌فهمی.

## ۳. توضیح پایه
طبق JVMS §5، JVM کلاس‌ها را **dynamically** load، link و initialize می‌کند:

```mermaid
flowchart LR
  L["Loading<br/>پیدا کردن binary و ساخت class"] --> V["Verification<br/>درستی ساختاری"]
  V --> P["Preparation<br/>ساخت static fieldها با مقدار پیش‌فرض"]
  P --> R["Resolution<br/>symbolic ref ← مقدار واقعی<br/>(ممکن است lazy باشد)"]
  R --> I["Initialization<br/>اجرای &lt;clinit&gt;"]
```

- **Loading**: پیدا کردن binary representation یک class با یک نام مشخص و ساختن class از روی آن.
- **Linking**: ترکیب class با run-time state ماشین مجازی تا قابل اجرا شود:
  - **Verification**: بررسی این‌که binary **ساختار درستی دارد**. اگر درست نباشد، `VerifyError`.
  - **Preparation**: ساختن static fieldها و مقداردهی آن‌ها به **مقدار پیش‌فرض**. هیچ کد Java اجرا نمی‌شود؛ initializerهای صریح در Initialization اجرا می‌شوند.
  - **Resolution**: تبدیل symbolic referenceهای run-time constant pool به مقادیر واقعی. instructionهایی مثل `new`، `getfield`، `invokevirtual` و … به آن نیاز دارند. Spec به implementation اجازه می‌دهد زمان linking را تا حدی **منعطف** انتخاب کند (مثلاً lazy).
- **Initialization**: اجرای متد initialization کلاس (`<clinit>`)، یعنی static initializerها و مقداردهی صریح static fieldها.

**Initialization دقیقاً کی؟** (JLS §12.4.1) فقط **درست قبل از اولین** مورد از این‌ها:
1. ساخت instance از کلاس
2. فراخوانی یک static method آن
3. مقداردهی به یک static field آن
4. **استفاده** از یک static field آن که **constant variable نیست**

و «A class or interface will not be initialized under any other circumstance.» (به‌جز چند متد reflection که در همان بخش ذکر شده‌اند.)

## ۴. توضیح پیشرفته
**۴.۱ Built-in class loaderها** (Javadoc کلاس `ClassLoader` در JDK 25):

| Loader | مسئولیت | parent |
|---|---|---|
| **Bootstrap** | class loader داخلی خود VM؛ معمولاً با `null` نمایش داده می‌شود | ندارد |
| **Platform** | platform classes: Java SE APIها و پیاده‌سازی‌هایشان | — |
| **System (Application)** | کلاس‌های application class path و module path | Platform (یا یکی از اجدادش) |

**Delegation model:** هر `ClassLoader` یک parent دارد و وقتی دنبال یک class می‌گردد، **معمولاً اول از parent می‌خواهد** و فقط اگر parent پیدا نکرد، خودش پیدا می‌کند. نتیجه: `java.lang.String` همیشه از Bootstrap می‌آید و یک jar نمی‌تواند به‌سادگی آن را جایگزین کند.

**۴.۲ هویت class.** طبق JVMS §5.3: «a class or interface is determined not by its name alone, but by a pair: its binary name and its **defining loader**». یعنی همان bytecode که با دو loader مختلف define شود، **دو class متفاوت** است. cast بین آن‌ها `ClassCastException` می‌دهد، حتی اگر نام‌ها یکی باشد. JVM با **loading constraints** جلوی ناسازگاری‌های خطرناک‌تر را هم می‌گیرد (`LinkageError`).

**۴.۳ Parallel-capable loaders.** طبق Javadoc، loader حین load کردن lock نگه می‌دارد. اگر delegation کاملاً سلسله‌مراتبی نباشد، loader باید **parallel capable** باشد (`registerAsParallelCapable`)، وگرنه ممکن است **deadlock** پیش بیاید.

**۴.۴ آرایه‌ها:** class آرایه‌ها را class loader نمی‌سازد؛ runtime خودش می‌سازد. loader آن همان loader نوع عنصر است (برای primitiveها: هیچ loaderی).

**۴.۵ ارتباط با Spring Boot:** application server و ابزارهای dev/hot-reload معمولاً از loaderهای جدا استفاده می‌کنند. اگر یک object از loader قبلی در cache یا static field بماند، هم `ClassCastException: X cannot be cast to X` و هم نگه‌داشتن کل loader قدیمی در Metaspace (leak) ممکن است رخ بدهد. (این اصلِ مکانیزم است؛ رفتار دقیق هر ابزار را در مستندات خودش بخوان.)

## ۵. مثال واقعی
یک سیستم plugin هر plugin را با `URLClassLoader` جدا load می‌کند تا dependencyها تداخل نکنند. یک plugin objectی از نوع `Event` را (که در jar خودش هم کپی شده) به core پاس می‌دهد و core خطای `class Event cannot be cast to class Event` می‌گیرد. راه‌حل: کلاس‌های **API مشترک** فقط در loader والد باشند و plugin آن‌ها را از طریق delegation ببیند، نه این‌که کپی خودش را define کند.
*(سناریوی آموزشی؛ در Practice عیناً بازسازی می‌شود.)*

## ۶. Practice (۱۵ دقیقه)
فایل: [`code/LoaderDemo.java`](code/LoaderDemo.java)
```bash
javac LoaderDemo.java
java LoaderDemo
java -Xlog:class+load=info LoaderDemo | grep LoaderDemo
```
خروجی روی سیستم ما (OpenJDK 21):
```
1) reading a compile-time constant:
  compile-time constant
2) reading a non-constant static field:
  Config.<clinit> runs now
  eu-west
3) loader hierarchy:
  LoaderDemo -> jdk.internal.loader.ClassLoaders$AppClassLoader@639fee48
  parent     -> jdk.internal.loader.ClassLoaders$PlatformClassLoader@677327b6
  String     -> null (null = bootstrap)
4) same bytes, two loaders:
  same name? true, same class? false
  Plugin loaded by LoaderDemo$IsolatingLoader@610455d6
  ClassCastException: class LoaderDemo$Plugin cannot be cast to class LoaderDemo$Plugin
    (LoaderDemo$Plugin is in unnamed module of loader 'isolating' ...; LoaderDemo$Plugin is in unnamed module of loader 'app')
```
تحلیل:
- (۱) خواندن `NAME` که **constant variable** است، `<clinit>` را اجرا **نکرد** (JLS §12.4.1).
- (۲) خواندن `region` (غیر constant) initialization را **درست قبل از استفاده** انجام داد.
- (۳) App ← Platform، و `String` از Bootstrap (`null`).
- (۴) `IsolatingLoader` قانون delegation را برای `Plugin` می‌شکند (child-first) و همان bytes را خودش define می‌کند: دو class با یک نام.

## ۷. اشتباهات رایج
1. فرض این‌که static initializer هنگام **load** شدن کلاس اجرا می‌شود. هنگام **اولین استفاده‌ی فعال** اجرا می‌شود.
2. عوض کردن مقدار یک `static final` constant در کتابخانه و انتظار این‌که کدِ کامپایل‌شده‌ی قبلی مقدار جدید را ببیند. constant variableها به initialization نیاز ندارند و ممکن است در کد مصرف‌کننده‌ی کامپایل‌شده باقی بمانند. (این مکانیزم «binary compatibility» در JLS فصل ۱۳ است؛ مطالعه‌ی اختیاری.)
3. منطق سنگین یا I/O در static initializer: startup کند می‌شود و خطا تبدیل به `ExceptionInInitializerError` می‌شود.
4. دو نسخه از یک jar روی classpath. کدام برنده می‌شود به ترتیب جست‌وجو بستگی دارد. با `-Xlog:class+load` بررسی کن.
5. custom ClassLoader بدون `getClassLoadingLock` یا بدون parallel capability در محیط چندنخی.

## ۸. Trade-offها
| انتخاب | مزیت | هزینه |
|---|---|---|
| Parent-first (پیش‌فرض) | امنیت و سازگاری؛ کلاس‌های core قابل جایگزینی نیستند | plugin نمی‌تواند نسخه‌ی متفاوتی از یک dependency مشترک داشته باشد |
| Child-first (isolation) | هر plugin dependencyهای خودش را دارد | `ClassCastException` در مرز APIها، Metaspace بیشتر، ریسک leak |
| Lazy initialization (رفتار پیش‌فرض) | startup سریع‌تر | خطای initialization دیر و در اولین استفاده ظاهر می‌شود |
| Eager init (مثلاً warm-up در startup) | خطا زود ظاهر می‌شود و latency اولین request کمتر است | startup کندتر |

## ۹. تمرین (۱۰ دقیقه)
> (۱) در `LoaderDemo` خط `NAME` را به `static final String NAME = String.valueOf("x");` تغییر بده. پیش‌بینی کن آیا `<clinit>` در مرحله‌ی ۱ اجرا می‌شود، بعد اجرا کن و با JLS §12.4.1 توضیح بده.
> (۲) راه‌حلی بنویس که در مثال plugin، cast درست کار کند. کدام کلاس‌ها باید کجا load شوند؟

## ۱۰. Quiz
1. در Preparation چه اتفاقی می‌افتد؟ (a) اجرای static initializer (b) ساخت static fieldها با مقدار پیش‌فرض (c) verify کردن bytecode (d) resolve کردن متدها
2. کدام **باعث initialization** کلاس `C` نمی‌شود؟ (a) `new C()` (b) فراخوانی static method از `C` (c) خواندن یک constant variable از `C` (d) مقداردهی به static field از `C`
3. `String.class.getClassLoader()` چه برمی‌گرداند؟ (a) AppClassLoader (b) PlatformClassLoader (c) `null` (bootstrap) (d) exception
4. هویت یک class در runtime با چه چیزی تعیین می‌شود؟ (a) نام کامل (b) نام کامل + defining loader (c) hash فایل class (d) module
5. **(باز)** چرا در یک plugin system با loaderهای child-first، interfaceهای API مشترک باید فقط در loader والد باشند؟

<details><summary>کلید پاسخ</summary>

1. **b**: JVMS §5.4.2؛ initializerهای صریح در Initialization اجرا می‌شوند.
2. **c**: JLS §12.4.1: «used and the field is not a constant variable».
3. **c**: bootstrap «typically represented as null».
4. **b**: JVMS §5.3.
5. اگر هر plugin کپی خودش از interface را define کند، هر کپی (name + loader) یک class جداست و core نمی‌تواند objectهای plugin را به نوع خودش cast کند. وقتی interface فقط در parent باشد، همه از طریق delegation **همان** class را می‌بینند.
</details>

## ۱۱. سؤال‌های مصاحبه
1. مراحل load، link و initialize را توضیح بده. Verification چه چیزی را بررسی می‌کند؟
2. فرق `ClassNotFoundException` و `NoClassDefFoundError` چیست؟ (سرنخ: یکی exception بارگذاری صریح است و دیگری خطای linkage. با Javadoc هرکدام چک کن.)
3. `ClassCastException: X cannot be cast to X` چطور ممکن است؟
4. delegation model چیست و چرا امنیت را بالا می‌برد؟
5. چرا static initializer سنگین ایده‌ی بدی است؟

## ۱۲. منابع (خوانده‌شده)
- JVMS SE 25, Chapter 5 — *Loading, Linking, and Initializing*: https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-5.html
- JLS SE 25, §12.4.1 *When Initialization Occurs*: https://docs.oracle.com/javase/specs/jls/se25/html/jls-12.html
- `java.lang.ClassLoader` Javadoc (JDK 25): https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ClassLoader.html
- *The java Command* (`-Xlog:class+load`): https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html

## ۱۳. نکات کلیدی
- Load → Link (Verify، Prepare، Resolve) → Initialize. Resolution می‌تواند lazy باشد.
- Initialization فقط با استفاده‌ی فعال رخ می‌دهد. constant variableها استثنا هستند.
- Bootstrap → Platform → App، با **parent-first delegation**.
- Class = (binary name، defining loader). همان bytes با دو loader یعنی دو class.

## ۱۴. Journal
- خروجی Practice و جواب تمرین (۱): …
- آیا در پروژه‌ی خودم custom ClassLoader، plugin یا hot reload داریم؟
- چه چیزی مبهم است؟ اعتمادبه‌نفس (۱ تا ۵): …
