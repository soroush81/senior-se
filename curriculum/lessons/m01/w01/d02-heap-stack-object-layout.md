---
id: m01-w01-d02
title: "Day 2 — Heap vs Stack، Object Layout و Escape Analysis"
kind: CORE
status: VALIDATED
statusNote: "منابع خوانده و کد اجرا شده؛ هنوز بازبینی انسانی نشده"
difficulty: 3
minutes: 60
topics: [java.memory-layout]
code: [code/Escape.java]
references:
  - {title: "JVMS SE 25, Chapter 2 (§2.5.3 Heap، §2.6 Frames)", url: https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-2.html}
  - {title: "Java HotSpot Virtual Machine Performance Enhancements (JDK 25): Compressed Oops، Escape Analysis", url: https://docs.oracle.com/en/java/javase/25/vm/java-hotspot-virtual-machine-performance-enhancements.html}
  - {title: "JEP 450 — Compact Object Headers (Experimental): header layout (mark word / class word)", url: https://openjdk.org/jeps/450}
  - {title: "JEP 519 — Compact Object Headers (product feature در JDK 25، پیش‌فرض نیست)", url: https://openjdk.org/jeps/519}
  - {title: "HotSpot GC Tuning Guide (JDK 25): Generational Garbage Collection (پیش‌خوان روز ۳)", url: https://docs.oracle.com/en/java/javase/25/gctuning/garbage-collector-implementation.html}
  - {title: "JOL (Java Object Layout)", url: https://openjdk.org/projects/code-tools/jol/}
---
# Day 2 — Heap vs Stack، Object Layout و Escape Analysis

**ماه ۱ · هفته ۱ · روز ۲** · سختی: ۳ از ۵ · زمان: ۶۰ دقیقه · Competency: CS، Java، Performance

| بخش | زمان |
|---|---|
| Review (Day 1) | ۵ |
| Lesson | ۲۰ |
| Practice (کد) | ۱۵ |
| Exercise | ۱۰ |
| Quiz | ۵ |
| Journal | ۵ |

---

## ۰. Review از Day 1 (۵ دقیقه، بدون نگاه به درس)
1. Heap و Method Area: shared یا per-thread؟
2. یک Frame از چه سه بخشی تشکیل شده است؟
3. در HotSpot امروزی class metadata کجا نگه داشته می‌شود؟

<details><summary>جواب‌ها</summary>

1. هر دو shared هستند.
2. Local variable array، operand stack، و reference به run-time constant pool.
3. در native memory (Metaspace)؛ PermGen طبق JEP 122 حذف شد.
</details>

## ۱. اهداف یادگیری
- دقیق بگویی چه چیزی روی stack و چه چیزی روی heap است، و افسانه‌ی «primitiveها همیشه روی stack هستند» را رد کنی.
- ساختار یک object در HotSpot را توضیح بدهی: **header** (mark word + class word)، fieldها، و **alignment**.
- بفهمی **Compressed Oops** چیست و چرا مرز حدوداً ۳۲ گیگابایتی برای `-Xmx` مهم است.
- **Escape Analysis** و سه حالت escape را توضیح بدهی و بدانی HotSpot **دقیقاً** چه بهینه‌سازی‌ای انجام می‌دهد و چه کاری نمی‌کند.
- با اندازه‌گیری (نه حدس) اثر escape analysis را روی allocation ببینی.

## ۲. چرا در مهندسی واقعی مهم است؟
- **Allocation rate** یکی از عوامل اصلی فشار روی GC است. اگر بدانی کجا object ساخته می‌شود و کجا JIT آن را حذف می‌کند، می‌دانی کدام «بهینه‌سازی دستی» واقعاً لازم است و کدام فقط کد را زشت می‌کند.
- اندازه‌ی objectها تعیین می‌کند چند میلیون entity در cache جا می‌شود. فرق ۱۶ و ۲۴ بایت برای ۱۰۰ میلیون object حدود ۸۰۰ مگابایت است.
- انتخاب `-Xmx` کمی بالای ۳۲ گیگابایت ممکن است Compressed Oops را خاموش کند و heap مؤثر را **کمتر** کند. این یک تصمیم واقعی در capacity planning است.

## ۳. توضیح پایه (Fundamentals)
**چه چیزی کجاست؟** (بر پایه‌ی Day 1 و JVMS §2.5–2.6)

| چیز | کجا |
|---|---|
| local variable از نوع `int` داخل متد | local variable array در Frame (روی JVM stack همان thread) |
| local variable از نوع reference مثل `Order o` | **خود reference** در Frame است؛ **object** روی heap است |
| field از نوع `int` داخل یک object | روی heap، داخل همان object |
| آرایه (حتی `int[]`) | روی heap («all class instances and arrays») |
| static field | جزو داده‌ی class است، نه داخل یک instance |

> قانون ساده: **Frame فقط local variableها و مقادیر میانی را نگه می‌دارد. هر object و آرایه از نظر Spec روی heap است.** این‌که JIT ممکن است بعضی allocationها را کاملاً حذف کند (بخش ۴) چیزی است که implementation انجام می‌دهد؛ Spec چنین چیزی نمی‌گوید.

**Object در HotSpot از چه تشکیل شده؟** طبق JEP 450، header هر object در HotSpot روی 64-bit از دو بخش تشکیل شده:
- **Mark word**: هم‌اندازه‌ی یک machine address است و چیزهایی مثل identity hash code، سن object برای GC (GC age) و tag bits را نگه می‌دارد.
- **Class word**: اشاره‌گر به metadataی class.

اندازه‌ی کل header طبق همان JEP بین **96 و 128 بیت** (۱۲ تا ۱۶ بایت) است. بعد از header، fieldها می‌آیند. طبق مستندات Oracle، objectها روی **مرز ۸ بایتی (8-byte aligned)** قرار می‌گیرند، پس اندازه‌ی نهایی به مضرب ۸ گرد می‌شود.

```mermaid
flowchart LR
  subgraph Obj["Point(int x, int y) روی heap"]
    MW["Mark word<br/>8 bytes"] --> CW["Class word<br/>4 bytes (compressed)"] --> X["x: int<br/>4 bytes"] --> Y["y: int<br/>4 bytes"] --> PAD["padding<br/>4 bytes"]
  end
```
> این نقشه با اندازه‌گیری Practice سازگار است (۲۴ بایت برای هر `Point`)، ولی ترتیب دقیق fieldها را خودمان ندیده‌ایم. ابزار JOL ترتیب را دقیق نشان می‌دهد (بخش ۶، اختیاری).

## ۴. توضیح پیشرفته (Advanced)
**۴.۱ Compressed Oops.** طبق مستندات Oracle، یک **oop** (ordinary object pointer) اشاره‌گر مدیریت‌شده به یک object است و روی سیستم 64-bit معمولاً ۶۴ بیت است. چون objectها 8-byte aligned هستند، HotSpot اشاره‌گرها را به‌شکل **32-bit offset از آدرس پایه‌ی heap** نگه می‌دارد و با ضرب در ۸ آدرس واقعی را می‌سازد. نتیجه: حداکثر حدود **۴ میلیارد object یا heap حدود ۳۲ گیگابایت**. طبق همان سند، Compressed Oops برای `-Xmx` **کمتر از ۳۲ گیگابایت** (و وقتی `-Xmx` تعیین نشده) به‌طور پیش‌فرض فعال است.
پیامد عملی: heap با `-Xmx` کمی بیشتر از ۳۲ گیگابایت اشاره‌گرهای ۶۴ بیتی دارد. هر reference بزرگ‌تر می‌شود و ممکن است فضای مفید از heap حدود ۳۱ گیگابایتی **کمتر** شود.

**۴.۲ Compact Object Headers (JDK 24/25).** JEP 450 در JDK 24 به‌صورت experimental اضافه شد و header را به **۶۴ بیت (۸ بایت)** کاهش می‌دهد. JEP 519 آن را در **JDK 25** به **product feature** تبدیل کرد (با `-XX:+UseCompactObjectHeaders`)، ولی طبق همان JEP **پیش‌فرض نیست**. یعنی در JDK 25 به‌طور پیش‌فرض همان header قبلی را داری و compact headers را باید خودت فعال کنی.

**۴.۳ Escape Analysis.** طبق مستندات HotSpot، escape analysis تکنیکی است که با آن **Server Compiler (C2)** محدوده‌ی استفاده از یک object جدید را تحلیل می‌کند. این قابلیت از Java SE 6u23 به‌طور پیش‌فرض فعال است. سه حالت escape:

| حالت | معنی | مثال |
|---|---|---|
| **GlobalEscape** | object از متد و thread خارج می‌شود | ذخیره در static field، return شدن |
| **ArgEscape** | به‌عنوان argument پاس داده می‌شود ولی global escape نمی‌کند | پاس دادن به متدی که فقط از آن می‌خواند |
| **NoEscape** | scalar replaceable: allocation می‌تواند از کد تولیدشده حذف شود | `Point` موقت داخل یک متد |

**نکته‌ی مهم (و افسانه‌ی رایج):** طبق همان سند، C2 allocationهای scalar replaceable و lockهای مرتبط با آن‌ها را **حذف** می‌کند، ولی **«It does not replace a heap allocation with a stack allocation»**. یعنی HotSpot object را «روی stack» نمی‌سازد. یا allocation را حذف می‌کند و fieldها را به متغیرهای ساده (scalarها) تبدیل می‌کند، یا object روی heap ساخته می‌شود.

**۴.۴ چرا این به JIT وابسته است؟** escape analysis فقط برای کدی اجرا می‌شود که C2 کامپایلش کرده است. کد interpret شده یا کد سرد (cold) همچنان allocation واقعی دارد. نتیجه: microbenchmark بدون warm-up گمراه‌کننده است (روز ۵: JMH).

## ۵. مثال واقعی
یک endpoint محاسبه‌ی قیمت در هر request هزاران `Money` و `Range` موقت می‌سازد. تیمی که escape analysis را نمی‌شناسد کد را با object pool و آرایه‌های primitive «بهینه» می‌کند. کد پیچیده می‌شود و baseline هم اندازه‌گیری نشده است. اگر این objectها NoEscape باشند، احتمالاً C2 allocation را حذف کرده و این بهینه‌سازی هیچ سودی ندارد. ولی اگر همان objectها در یک `List` جمع یا به یک logger async پاس داده شوند، escape می‌کنند و allocation واقعی دارند. **راه درست: اول allocation rate را اندازه بگیر** (مثل Practice یا با JFR در روز ۵ هفته‌ی ۳)، بعد تصمیم بگیر.
*(سناریوی آموزشی ساختگی.)*

## ۶. مثال Java (Practice — ۱۵ دقیقه)
فایل: [`code/Escape.java`](code/Escape.java)
```java
import java.lang.management.ManagementFactory;

public class Escape {
    record Point(int x, int y) {}

    static long distanceSquared(int a, int b) {
        Point p = new Point(a, b);          // never leaves this method: a NoEscape candidate
        return (long) p.x() * p.x() + (long) p.y() * p.y();
    }

    public static void main(String[] args) {
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long sum = 0;
        for (int round = 0; round < 5; round++) {
            long before = bean.getCurrentThreadAllocatedBytes();
            for (int i = 0; i < 10_000_000; i++) {
                sum += distanceSquared(i, i + 1);
            }
            long after = bean.getCurrentThreadAllocatedBytes();
            System.out.printf("round %d: allocated %,d bytes%n", round, after - before);
        }
        System.out.println(sum);
    }
}
```
```bash
javac Escape.java
java Escape
java -XX:-DoEscapeAnalysis Escape
```
خروجی روی سیستم ما (OpenJDK 21):

| اجرا | round 0 | round 1–4 |
|---|---|---|
| پیش‌فرض (escape analysis روشن) | 587,904 bytes | **0 bytes** |
| `-XX:-DoEscapeAnalysis` | 240,004,464 bytes | **240,000,000 bytes** |

تحلیل:
- با escape analysis خاموش، ۱۰ میلیون `Point` در هر round ساخته می‌شود: ۲۴۰٬۰۰۰٬۰۰۰ ÷ ۱۰٬۰۰۰٬۰۰۰ = **۲۴ بایت برای هر `Point`**. این عدد با header حدود ۱۲ بایت + دو `int` (۸ بایت) = ۲۰ بایت، که به مضرب ۸ (یعنی ۲۴) گرد شده، سازگار است.
- با escape analysis روشن، بعد از کامپایل JIT allocation به **صفر** می‌رسد. allocation کمِ round 0 مربوط به چیزهای دیگری است (مثلاً کار `printf`) که قبل از اولین اندازه‌گیری یا در طول آن رخ داده است.
- این را خودت اجرا کن و عددها را در Journal بنویس.

**اختیاری (+۵ دقیقه، اگر وقت داشتی):** با [JOL](https://openjdk.org/projects/code-tools/jol/) (ابزار رسمی OpenJDK برای تحلیل object layout) layout دقیق `Point` را ببین. ما این ابزار را در محیط خودمان اجرا نکرده‌ایم، پس خروجی را خودت بررسی کن. سؤال: ترتیب fieldها و اندازه‌ی header دقیقاً چند بایت است؟

## ۷. اشتباهات رایج
1. «Escape analysis objectها را روی stack می‌سازد.» مستندات HotSpot صریحاً می‌گوید heap allocation را با stack allocation جایگزین **نمی‌کند**؛ allocation را حذف می‌کند (scalar replacement).
2. «پس می‌توانم هر چقدر خواستم object موقت بسازم.» فقط وقتی NoEscape باشد و کد JIT شده باشد. در کد سرد، یا وقتی object escape کند، allocation واقعی است.
3. گذاشتن `-Xmx` روی ۳۲g یا ۳۳g «برای اطمینان»، بدون توجه به Compressed Oops.
4. تخمین اندازه‌ی object با جمع کردن fieldها، بدون header و padding.
5. «Compact Object Headers در JDK 25 پیش‌فرض است.» نه؛ طبق JEP 519 product feature شده ولی پیش‌فرض نیست.

## ۸. Trade-offها
| تصمیم | مزیت | هزینه |
|---|---|---|
| object کوچک immutable (record) به‌جای چند primitive جدا | کد خواناتر و امن‌تر؛ اگر NoEscape باشد معمولاً بدون هزینه‌ی allocation | اگر escape کند، allocation و فشار GC |
| object pooling دستی | allocation کمتر در کد واقعاً داغ و escape‌کننده | پیچیدگی، باگ‌های state مشترک، معمولاً بی‌فایده در برابر GCهای مدرن (اول اندازه بگیر) |
| `-Xmx` بالای ۳۲ گیگابایت | حافظه‌ی خام بیشتر | از دست رفتن Compressed Oops و referenceهای بزرگ‌تر |
| `-XX:+UseCompactObjectHeaders` (JDK 25) | header ۸ بایتی و footprint کمتر | هنوز پیش‌فرض نیست؛ قبل از استفاده در production روی workload خودت تست کن |

## ۹. تمرین (Exercise — ۱۰ دقیقه)
کوتاه بنویس (حداکثر ۱۵۰ کلمه):
> متد `distanceSquared` را طوری تغییر بده که `Point` **escape کند**، بدون این‌که نتیجه‌ی محاسبه عوض شود. مثلاً آن را در یک `static List<Point>` نگه دار یا در یک `static Point last` ذخیره کن.
> (۱) حدس بزن خروجی allocation چه می‌شود، بعد اجرا کن و مقایسه کن.
> (۲) state escape جدید چیست (GlobalEscape، ArgEscape یا NoEscape) و چرا؟
> (۳) در کد Spring Boot خودت یک جای واقعی پیدا کن که objectهای موقت احتمالاً escape می‌کنند.

## ۱۰. Quiz (۵ دقیقه)
1. در `class Order { int qty; }`، فیلد `qty` یک instance کجاست؟ (a) Frame متد سازنده (b) داخل object روی heap (c) Method Area (d) operand stack
2. طبق مستندات HotSpot، وقتی object در حالت NoEscape باشد، C2 چه کاری می‌کند؟ (a) آن را روی stack می‌سازد (b) allocation را حذف می‌کند (scalar replacement) (c) آن را به Old Generation می‌برد (d) هیچ کاری
3. Compressed Oops چرا تا heap حدود ۳۲ گیگابایت کار می‌کند؟ (a) چون JVM فقط ۳۲ گیگابایت را پشتیبانی می‌کند (b) چون offset سی‌ودوبیتی در ۸ ضرب می‌شود و objectها 8-byte aligned هستند (c) چون سیستم‌عامل محدودیت دارد (d) چون GC اجازه نمی‌دهد
4. در JDK 25، Compact Object Headers: (a) پیش‌فرض و header ۸ بایتی است (b) product feature است ولی پیش‌فرض نیست (c) هنوز experimental است (d) حذف شده است
5. **(سؤال باز)** چرا یک microbenchmark که فقط ۱۰۰ بار یک متد را صدا می‌زند ممکن است allocation زیادی نشان بدهد، در حالی که همان کد در production تقریباً allocation ندارد؟

<details><summary>کلید پاسخ</summary>

1. **b**: fieldها داخل object روی heap هستند؛ فقط local variableها در Frame هستند.
2. **b**: مستندات: allocationهای scalar replaceable را حذف می‌کند و «does not replace a heap allocation with a stack allocation».
3. **b**: 32-bit object offset × 8 + heap base؛ حدود ۴ میلیارد object یا حدود ۳۲ گیگابایت.
4. **b**: JEP 519 (Release 25)؛ Non-Goals: پیش‌فرض کردن آن هدف نیست.
5. نکات کلیدی: escape analysis کار C2 است و فقط روی کد داغی که JIT کامپایل کرده انجام می‌شود. ۱۰۰ فراخوانی معمولاً هنوز interpret می‌شود یا با C1 کامپایل شده، پس allocation واقعی دارد. در production کد داغ با C2 کامپایل می‌شود. درس: warm-up و ابزار درست (JMH، روز ۵).
</details>

## ۱۱. سؤال‌های مصاحبه
1. «primitiveها روی stack و objectها روی heap هستند.» این جمله را دقیق‌تر کن.
2. Escape analysis چیست و HotSpot با objectهای NoEscape دقیقاً چه می‌کند؟
3. چرا تیم‌ها `-Xmx31g` را به `-Xmx33g` ترجیح می‌دهند؟
4. اندازه‌ی تقریبی یک object با دو field از نوع `int` در HotSpot چقدر است؟ چطور آن را اندازه می‌گیری، نه حدس می‌زنی؟
5. کی object pooling در Java امروزی منطقی است؟

## ۱۲. منابع (خوانده‌شده برای این درس)
- JVMS SE 25, Chapter 2 (§2.5.3 Heap، §2.6 Frames): https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-2.html
- *Java HotSpot Virtual Machine Performance Enhancements* (JDK 25): Compressed Oops، Escape Analysis: https://docs.oracle.com/en/java/javase/25/vm/java-hotspot-virtual-machine-performance-enhancements.html
- JEP 450 — *Compact Object Headers (Experimental)*: header layout (mark word / class word): https://openjdk.org/jeps/450
- JEP 519 — *Compact Object Headers* (product feature در JDK 25، پیش‌فرض نیست): https://openjdk.org/jeps/519
- *HotSpot GC Tuning Guide* (JDK 25): Generational Garbage Collection (پیش‌خوان روز ۳): https://docs.oracle.com/en/java/javase/25/gctuning/garbage-collector-implementation.html
- JOL (Java Object Layout): https://openjdk.org/projects/code-tools/jol/

## ۱۳. نکات کلیدی
- Frame فقط local variableها و مقادیر میانی را دارد. **هر object و آرایه روی heap است** (از نظر Spec).
- Object در HotSpot = header (حدود ۱۲ تا ۱۶ بایت) + fieldها + padding تا مضرب ۸. `Point(int,int)` = **۲۴ بایت** (اندازه‌گیری‌شده).
- Compressed Oops تا heap حدود ۳۲ گیگابایت referenceها را ۳۲ بیتی نگه می‌دارد. از این مرز آگاهانه عبور کن.
- Escape analysis (C2) allocationهای NoEscape را **حذف** می‌کند؛ **stack allocation نمی‌کند**.
- اول allocation را اندازه بگیر، بعد بهینه کن.

## ۱۴. Journal (۵ دقیقه)
- عددهای Practice روی سیستم من: …
- تمرین escape: حدسم درست بود؟
- چه چیزی هنوز مبهم است؟
- اعتمادبه‌نفس من (۱ تا ۵): …
