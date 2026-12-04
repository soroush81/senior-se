---
id: m01-w01-d01
title: "Day 1 — JVM Architecture: Run-Time Data Areas و Frame"
kind: CORE
status: VALIDATED
statusNote: "منابع خوانده و کد اجرا شده؛ هنوز بازبینی انسانی نشده"
difficulty: 2
minutes: 60
topics: [java.jvm-architecture]
code: [code/JvmTour.java]
references:
  - {title: "JVMS SE 25, Chapter 2 — The Structure of the Java Virtual Machine (§2.5 Run-Time Data Areas, §2.6 Frames)", url: https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-2.html}
  - {title: "JVMS SE 25, Chapter 5 — Loading, Linking, and Initializing (پیش‌خوان روز ۴)", url: https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-5.html}
  - {title: "JEP 122 — Remove the Permanent Generation", url: https://openjdk.org/jeps/122}
  - {title: "The java Command (JDK 25) — -Xss, -Xmx, -XX:MaxMetaspaceSize, -Xlog", url: https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html}
  - {title: "The javap Command (JDK 25)", url: https://docs.oracle.com/en/java/javase/25/docs/specs/man/javap.html}
  - {title: "Java Virtual Machine Technology Overview (JDK 25 VM Guide)", url: https://docs.oracle.com/en/java/javase/25/vm/java-virtual-machine-technology-overview.html}
---
# Day 1 — JVM Architecture: Run-Time Data Areas و Frame

**ماه ۱ · هفته ۱ · روز ۱** · سختی: ۲ از ۵ · زمان: ۶۰ دقیقه · Competency: CS، Java

| بخش | زمان |
|---|---|
| Review (امروز روز اول است: Self-check کوتاه) | ۵ |
| Lesson | ۲۰ |
| Practice (کد) | ۱۵ |
| Exercise | ۱۰ |
| Quiz | ۵ |
| Journal | ۵ |

---

## ۰. Self-check (۵ دقیقه، بدون جستجو)
جواب‌ها را در دفترت بنویس؛ آخر جلسه دوباره نگاهشان کن:
1. وقتی `new Order()` اجرا می‌شود، این object دقیقاً کجای حافظه می‌رود؟
2. یک local variable از نوع `int` داخل یک متد کجا نگه داشته می‌شود؟
3. چرا `StackOverflowError` با `OutOfMemoryError` فرق دارد؟

## ۱. اهداف یادگیری
بعد از این جلسه باید بتوانی:
- Run-Time Data Areaهای JVM را نام ببری و بگویی کدام **per-thread** و کدام **shared** است.
- توضیح بدهی یک **Frame** چه چیزهایی دارد و چه زمانی ساخته و نابود می‌شود.
- با `javap -c` bytecode یک متد را بخوانی و نقش **operand stack** را ببینی.
- خطاهای `StackOverflowError` و `OutOfMemoryError` را به data area درست نسبت بدهی.
- فرق بین **JVM Specification** و **HotSpot implementation** را بدانی (مثلاً Method Area در برابر Metaspace).

## ۲. چرا در مهندسی واقعی مهم است؟
- در production، خطای `OutOfMemoryError: Metaspace` و `OutOfMemoryError: Java heap space` دو مشکل کاملاً متفاوت‌اند. اولی معمولاً از تعداد زیاد class (مثلاً تولید پویای proxy یا ClassLoader leak) می‌آید و دومی از objectهای زیاد. اگر data areaها را ندانی، تنظیم اشتباه (مثلاً بزرگ‌کردن `-Xmx` برای مشکل Metaspace) هیچ کمکی نمی‌کند.
- هر thread یک stack جدا دارد. پس هزاران platform thread یعنی هزاران stack. این پایه‌ی فهم Thread Pool sizing و Virtual Threads در هفته‌ی ۳ است.
- thread-safety از اینجا شروع می‌شود: چیزی که روی stack یک thread است (local variable) بین threadها share نمی‌شود، ولی هر چیزی روی heap ممکن است share شود.

## ۳. توضیح پایه (Fundamentals)
JVM Specification (فصل ۲، بخش 2.5) چند **Run-Time Data Area** تعریف می‌کند. بعضی با شروع JVM ساخته می‌شوند و تا پایان JVM باقی‌اند (**shared**). بعضی دیگر **per-thread** هستند: با ساخت thread ساخته و با پایان آن نابود می‌شوند.

| Data Area | Per-thread / Shared | چه چیزی نگه می‌دارد | خطای مرتبط طبق Spec |
|---|---|---|---|
| **pc Register** | per-thread | آدرس instruction در حال اجرا (برای متد `native` مقدارش undefined است) | — |
| **JVM Stack** | per-thread | Frameها: local variables و partial results | `StackOverflowError`؛ و `OutOfMemoryError` اگر گسترش یا ساخت stack ممکن نباشد |
| **Heap** | shared | همه‌ی class instanceها و آرایه‌ها | `OutOfMemoryError` |
| **Method Area** | shared | ساختارهای هر class: run-time constant pool، داده‌ی field و method، کد متدها و constructorها | `OutOfMemoryError` |
| **Run-Time Constant Pool** | هر class یکی (داخل Method Area) | ثابت‌ها و symbolic referenceها به متدها و fieldها | `OutOfMemoryError` |
| **Native Method Stack** | معمولاً per-thread (اختیاری) | برای متدهای native («C stacks») | `StackOverflowError` / `OutOfMemoryError` |

```mermaid
flowchart TB
  subgraph Shared["Shared (همه‌ی threadها)"]
    H["Heap<br/>objects + arrays<br/>(GC)"]
    MA["Method Area<br/>per-class data, code<br/>+ Run-Time Constant Pool"]
  end
  subgraph T1["Thread 1"]
    PC1["pc register"]
    S1["JVM Stack<br/>Frame: main<br/>Frame: add (current)"]
  end
  subgraph T2["Thread 2"]
    PC2["pc register"]
    S2["JVM Stack<br/>Frame: run<br/>Frame: recurse ..."]
  end
  S1 -- "reference" --> H
  S2 -- "reference" --> H
  S1 -. "constant pool ref" .-> MA
```

**Frame** (بخش 2.6): با هر **method invocation** یک Frame جدید ساخته می‌شود و وقتی متد تمام شود (عادی یا با exception) از بین می‌رود. هر Frame دارد:
1. **آرایه‌ی Local Variables** (شامل پارامترها)
2. **Operand Stack** (محل محاسبات میانی bytecode)
3. **reference به Run-Time Constant Pool** کلاس متد جاری

اندازه‌ی local variable array و operand stack در **compile-time** مشخص و همراه کد متد در class file ذخیره می‌شود. در هر thread فقط یک Frame فعال است: **current frame**. نکته‌ی مهم Spec: Frameی که یک thread ساخته **local همان thread است و thread دیگری نمی‌تواند به آن reference داشته باشد.**

## ۴. توضیح پیشرفته (Advanced)
**۴.۱ Spec در برابر Implementation.** JVMS عمداً خیلی چیزها را باز می‌گذارد:
- حافظه‌ی Stack، Heap و Method Area **لازم نیست contiguous** باشد.
- Spec می‌گوید چون JVM stack فقط push/pop می‌شود، «frames may be heap allocated».
- Method Area «logically part of the heap» است، ولی Spec محل آن و سیاست مدیریتش را تعیین نمی‌کند.
- Spec هیچ الگوریتم GC خاصی را الزامی نمی‌کند.

**۴.۲ HotSpot و Metaspace.** در HotSpot (JVM رایج در OpenJDK)، طبق JEP 122، **Permanent Generation حذف شد** و class metadata به native memory منتقل شد. این همان چیزی است که امروز Metaspace می‌نامیم. گزینه‌ی `-XX:MaxMetaspaceSize` طبق مستندات دستور `java`، «maximum amount of native memory that can be allocated for class metadata» را تعیین می‌کند و پیش‌فرضش **نامحدود** است. پس Method Area مفهوم Spec است و Metaspace پیاده‌سازی HotSpot برای metadataی کلاس‌ها.

**۴.۳ Execution Engine.** طبق مستندات Oracle، HotSpot برنامه را با یک **interpreter** شروع می‌کند، **hot spot**ها (کد پرکاربرد) را شناسایی می‌کند و فقط همان بخش‌ها را با **adaptive compiler** (مثلاً با inlining) کامپایل می‌کند. جزئیات JIT روز ۵ همین هفته است.

**۴.۴ Bytecode و Operand Stack.** JVM یک **stack machine** است: instructionها operandها را از operand stack برمی‌دارند و نتیجه را رویش می‌گذارند. در Practice همین را با `javap -c` می‌بینی.

## ۵. مثال واقعی
یک سرویس Spring Boot بعد از چند روز با `OutOfMemoryError: Metaspace` از کار می‌افتد، ولی Heap Dump چیز غیرعادی نشان نمی‌دهد. علت: هر request یک ClassLoader یا proxy class جدید می‌سازد که آزاد نمی‌شود. بنابراین metadataی کلاس‌ها (Method Area / Metaspace) رشد می‌کند، نه Heap. راه درست: پیدا کردن leak (مثلاً با `-Xlog:class+load` و شمردن کلاس‌های load شده در طول زمان)، نه بزرگ‌کردن `-Xmx`.
*(این یک سناریوی آموزشی ساختگی است، نه گزارش یک incident واقعی.)*

## ۶. مثال Java (Practice — ۱۵ دقیقه)
فایل: [`code/JvmTour.java`](code/JvmTour.java)
```java
public class JvmTour {
    static int depth = 0;

    static void recurse() {          // each call pushes a new frame on this thread's JVM stack
        depth++;
        recurse();
    }

    static int add(int a, int b) {   // locals a, b live in the frame's local variable array
        int sum = a + b;             // computed on the frame's operand stack
        return sum;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("add = " + add(2, 3));

        Thread t = new Thread(() -> {
            try { recurse(); }
            catch (StackOverflowError e) { System.out.println("StackOverflowError at depth ~" + depth); }
        });
        t.start();
        t.join();

        Runtime rt = Runtime.getRuntime();
        System.out.printf("heap max = %d MB, total = %d MB, free = %d MB%n",
                rt.maxMemory() >> 20, rt.totalMemory() >> 20, rt.freeMemory() >> 20);
    }
}
```
اجرا کن و خروجی‌ها را مقایسه کن:
```bash
javac JvmTour.java
java JvmTour
java -Xss256k JvmTour
java -Xss4m -Xmx64m JvmTour
javap -c JvmTour
java -Xlog:class+load=info JvmTour | head -20
```
نمونه‌ی خروجی روی سیستم ما (OpenJDK 21؛ عددها روی سیستم تو فرق می‌کنند):
- پیش‌فرض: `StackOverflowError at depth ~22072`
- با `-Xss256k`: حدود ۲٬۵۷۵؛ با `-Xss4m`: حدود ۱۰۰٬۸۵۴ ← عمق تقریباً با اندازه‌ی stack متناسب است.
- با `-Xmx64m`: `heap max = 64 MB` ← اندازه‌ی Heap مستقل از stack تنظیم می‌شود.
- `javap -c` برای `add`:
```
0: iload_0     // push local 0 (a) onto operand stack
1: iload_1     // push local 1 (b)
2: iadd        // pop two ints, push a+b
3: istore_2    // pop into local 2 (sum)
4: iload_2
5: ireturn
```
- با `-Xlog:class+load=info` صدها کلاس (روی سیستم ما ۷۴۶ خط) حتی برای این برنامه‌ی کوچک load می‌شوند، از جمله `JvmTour` از مسیر فایل خودت.

> نکته: `-Xss` طبق مستندات `java`، اندازه‌ی **thread stack** را تعیین می‌کند (ممکن است به مضربی از page size گرد شود) و `-Xmx` حداکثر اندازه‌ی **heap** را.

## ۷. اشتباهات رایج
1. «primitiveها روی stack و objectها روی heap هستند.» نیمه‌درست است: یک field از نوع `int` در یک object، روی heap و داخل همان object است. فقط **local variable**ها داخل Frame هستند.
2. «Stack فقط StackOverflowError می‌دهد.» طبق Spec اگر ساخت stack یک thread جدید حافظه نداشته باشد، `OutOfMemoryError` رخ می‌دهد. این با ساختن هزاران thread دیده می‌شود.
3. یکی دانستن Method Area و Metaspace یا PermGen. اولی مفهوم Spec است و دومی پیاده‌سازی HotSpot. PermGen از JDK 8 حذف شده است.
4. حل هر `OutOfMemoryError` با بزرگ‌کردن `-Xmx`. اول ببین **کدام** data area پر شده است.
5. اعتماد به عدد «عمق recursion» به‌عنوان یک ثابت. این عدد به `-Xss`، اندازه‌ی Frame، JIT و سیستم‌عامل بستگی دارد.

## ۸. Trade-offها
| تصمیم | مزیت | هزینه |
|---|---|---|
| `-Xss` بزرگ‌تر | recursion عمیق‌تر | حافظه‌ی بیشتر برای **هر** thread؛ با threadهای زیاد جمعاً زیاد می‌شود |
| `-Xss` کوچک‌تر | threadهای بیشتر با همان حافظه | ریسک `StackOverflowError` در کدهای عمیق (مثلاً parserها یا frameworkهایی با call chain بلند) |
| محدود کردن Metaspace (`-XX:MaxMetaspaceSize`) | leak زودتر و قابل‌تشخیص fail می‌شود و کل native memory را نمی‌خورد | اگر حد کم باشد، برنامه‌ی سالم هم fail می‌شود |
| Heap بزرگ | GC کمتر و جای بیشتر برای objectها | سهم کمتر برای native memory و سیستم‌عامل؛ pause و footprint بیشتر (هفته‌ی ۱ روز ۳) |

## ۹. تمرین (Exercise — ۱۰ دقیقه)
پاسخ را کوتاه بنویس (حداکثر ۱۵۰ کلمه) و در Journal ذخیره کن. بعداً Mentor آن را review می‌کند:
> یک سرویس با ۲۰۰ platform thread اجرا می‌شود و `-Xss` آن ۱ MB است. تیم برای حل یک `StackOverflowError` در یک parser پیشنهاد می‌دهد `-Xss` به ۸ MB برسد.
> (۱) این تغییر روی **کدام** data area اثر دارد و چرا روی همه‌ی threadها؟
> (۲) یک ریسک این تغییر را بگو.
> (۳) یک راه‌حل جایگزین پیشنهاد بده که نیاز به تغییر تنظیم JVM نداشته باشد.

## ۱۰. Quiz (۵ دقیقه)
1. کدام‌یک **per-thread** است؟ (a) Heap (b) Method Area (c) pc Register (d) Run-Time Constant Pool
2. Frame کِی ساخته می‌شود؟ (a) با load شدن class (b) با هر method invocation (c) با ساخت هر object (d) با هر GC
3. instruction `iadd` عملوندهایش را از کجا برمی‌دارد؟ (a) Heap (b) Local Variable Array (c) Operand Stack (d) pc Register
4. در HotSpot امروزی class metadata کجا نگه داشته می‌شود؟ (a) PermGen (b) native memory (Metaspace) (c) operand stack (d) pc register
5. **(سؤال باز)** چرا Spec می‌گوید Frame یک thread توسط thread دیگر قابل reference نیست، و این چه ربطی به thread-safety متغیرهای local دارد؟

<details><summary>کلید پاسخ (بعد از جواب دادن باز کن)</summary>

1. **c**: هر JVM thread یک pc register خودش را دارد (JVMS §2.5.1).
2. **b**: «A new frame is created each time a method is invoked» (JVMS §2.6).
3. **c**: operand stack محل عملوندها و نتایج میانی است (JVMS §2.6).
4. **b**: طبق JEP 122، PermGen حذف شد؛ `-XX:MaxMetaspaceSize` حد native memory برای class metadata است.
5. نکات کلیدی: Frame روی JVM stack همان thread است و فقط همان thread به آن دسترسی دارد. پس local variableها (خودِ مقدار یا خودِ reference) ذاتاً share نمی‌شوند. ولی **object**ی که یک local reference به آن اشاره می‌کند روی heap است و اگر reference آن به thread دیگری برسد (escape کند)، دیگر thread-safe نیست.
</details>

## ۱۱. سؤال‌های مصاحبه
1. Run-time data areaهای JVM را نام ببر. کدام shared و کدام per-thread هستند؟
2. فرق `OutOfMemoryError: Java heap space` و `OutOfMemoryError: Metaspace` چیست و هرکدام را چطور debug می‌کنی؟
3. چرا ساختن ۱۰٬۰۰۰ platform thread ممکن است بدون پر شدن Heap با `OutOfMemoryError` شکست بخورد؟
4. Spec می‌گوید «Method Area logically part of the heap» است. پس چرا `-Xmx` آن را محدود نمی‌کند؟
5. یک متد ساده را با `javap -c` توضیح بده. Local variable array و operand stack چه نقشی دارند؟

## ۱۲. منابع (خوانده‌شده برای این درس)
- JVMS SE 25, Chapter 2 — *The Structure of the Java Virtual Machine* (§2.5 Run-Time Data Areas, §2.6 Frames): https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-2.html
- JVMS SE 25, Chapter 5 — *Loading, Linking, and Initializing* (پیش‌خوان روز ۴): https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-5.html
- JEP 122 — *Remove the Permanent Generation*: https://openjdk.org/jeps/122
- *The java Command* (JDK 25) — `-Xss`, `-Xmx`, `-XX:MaxMetaspaceSize`, `-Xlog`: https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html
- *The javap Command* (JDK 25): https://docs.oracle.com/en/java/javase/25/docs/specs/man/javap.html
- *Java Virtual Machine Technology Overview* (JDK 25 VM Guide): https://docs.oracle.com/en/java/javase/25/vm/java-virtual-machine-technology-overview.html

**مطالعه‌ی بیشتر (اختیاری):** کل §2.5 تا §2.6.2 در JVMS (حدود ۱۵ دقیقه).

## ۱۳. نکات کلیدی (Key Takeaways)
- Shared: **Heap** و **Method Area** (همراه run-time constant pool). Per-thread: **pc register**، **JVM stack**، و معمولاً **native method stack**.
- هر method invocation یعنی یک **Frame** = local variables + operand stack + ref به constant pool. اندازه‌ها در compile-time مشخص می‌شوند.
- Frame مال همان thread است. local variableها share نمی‌شوند ولی objectها روی heap ممکن است share شوند.
- Spec ≠ HotSpot: Method Area مفهوم Spec است و در HotSpot class metadata در **Metaspace** (native memory) نگه داشته می‌شود.
- قبل از تنظیم JVM، اول بفهم **کدام** data area مشکل دارد.

## ۱۴. Journal (۵ دقیقه)
- امروز چه یاد گرفتم؟ (۳ خط)
- چه چیزی هنوز مبهم است؟
- جواب‌های Self-check اول جلسه را دوباره بخوان: کدام عوض شد؟
- اعتمادبه‌نفس من در این موضوع از ۱ تا ۵: …

> وقتی اپلیکیشن آماده شد، این Journal و جواب Exercise را آنجا وارد می‌کنی تا evidence ثبت شود. فعلاً در یک فایل یا دفتر نگهشان دار.
