---
id: m01-w01-d05
title: "Day 5 — JIT Compilation: Interpreter، C1/C2، Tiered Compilation و Deoptimization"
kind: CORE
status: VALIDATED
statusNote: "با یک استثنا: benchmark بخش JMH در محیط ما اجرا نشده و برچسب «اجرا نشده» دارد."
difficulty: 4
minutes: 60
topics: [java.jit, java.benchmarking]
code: [code/JitDemo.java, code/jmh/DeadCodeBenchmark.java]
references:
  - {title: "Java Virtual Machine Technology Overview (JDK 25)", url: https://docs.oracle.com/en/java/javase/25/vm/java-virtual-machine-technology-overview.html}
  - {title: "Java HotSpot VM Performance Enhancements (Tiered Compilation، Segmented Code Cache)", url: https://docs.oracle.com/en/java/javase/25/vm/java-hotspot-virtual-machine-performance-enhancements.html}
  - {title: "Ergonomics (JDK 25)", url: https://docs.oracle.com/en/java/javase/25/gctuning/ergonomics.html}
  - {title: "HotSpot Glossary (C1، C2، deoptimization، dependency، OSR، nmethod)", url: https://openjdk.org/groups/hotspot/docs/HotSpotGlossary.html}
  - {title: "The java Command (-XX:+PrintCompilation، -XX:ReservedCodeCacheSize، -XX:-TieredCompilation)", url: https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html}
  - {title: "JMH", url: https://openjdk.org/projects/code-tools/jmh/}
---
# Day 5 — JIT Compilation: Interpreter، C1/C2، Tiered Compilation و Deoptimization

**ماه ۱ · هفته ۱ · روز ۵** · سختی: ۴ از ۵ · زمان: ۶۰ دقیقه · Competency: Java، Performance، CS

سختی ۴ است، پس زمان‌بندی تغییر کرده (طبق Adaptive Engine):

| Review | Lesson | Practice | Exercise | Quiz | Journal |
|---|---|---|---|---|---|
| ۳ | ۲۵ | ۱۵ | ۱۰ | ۵ | ۲ |

---

## ۰. Review (۳ دقیقه)
1. Initialization یک کلاس دقیقاً کی رخ می‌دهد؟
2. چرا ممکن است دو کلاس با نام یکسان قابل cast به هم نباشند؟

<details><summary>جواب‌ها</summary>

1. درست قبل از اولین `new`، فراخوانی static method، مقداردهی به static field، یا استفاده از static fieldی که constant variable نیست.
2. هویت class = (binary name، defining loader).
</details>

## ۱. اهداف یادگیری
- مسیر اجرای یک متد در HotSpot را توضیح بدهی: **interpreter → C1 (با profiling) → C2**.
- مفاهیم **profiling**، **speculative optimization**، **deoptimization** و **OSR** را بدانی.
- با `-XX:+PrintCompilation` ببینی چه متدی کی کامپایل می‌شود و کی کامپایلش دور ریخته می‌شود.
- بفهمی چرا **microbenchmark دستی** معمولاً اشتباه است و **JMH** چه مشکلاتی را حل می‌کند.

## ۲. چرا مهم است؟
- چند ثانیه‌ی اول بعد از deploy (cold JVM) latency بدتری دارد. استراتژی warm-up و canary به همین مربوط است.
- تصمیم‌های performance بر اساس benchmark غلط (بدون warm-up یا با dead code) در code review زیاد دیده می‌شود. Senior باید آن را تشخیص بدهد.
- کد polymorphic در مسیر داغ (hot path) ممکن است بعد از ورود یک نوع جدید ناگهان کند شود. امروز این را می‌بینی.

## ۳. توضیح پایه
طبق مستندات Oracle، HotSpot برنامه را با یک **interpreter** شروع می‌کند، کد را برای پیدا کردن **hot spot**ها تحلیل می‌کند و **فقط بخش‌های حیاتی را کامپایل می‌کند**. کد کم‌استفاده (که بیشتر برنامه را تشکیل می‌دهد) کامپایل نمی‌شود. کامپایلر **adaptive** است و از تکنیک‌هایی مثل **inlining** استفاده می‌کند.

دو کامپایلر (HotSpot Glossary):
- **C1**: کامپایلر سریع با بهینه‌سازی سبک (مقداری value numbering، inlining و class analysis).
- **C2** («opto»): کامپایلر با بهینه‌سازی شدید (global value numbering، constant propagation و …). escape analysis روز ۲ هم کار C2 بود.

**Tiered compilation** (از Java SE 7، طبق مستندات Oracle): بدون آن، interpreter اطلاعات profiling را جمع می‌کند و به کامپایلر می‌دهد. با آن، **C1 نسخه‌هایی از متدها می‌سازد که خودشان profiling جمع می‌کنند**. این کد خیلی سریع‌تر از interpreter است، پس هم startup بهتر می‌شود و هم profiling طولانی‌تر و دقیق‌تر برای C2 ممکن است. طبق *Ergonomics*، پیش‌فرض روی سرورها «Tiered compiler, using both C1 and C2» است.

```mermaid
flowchart LR
  I["Interpreter<br/>اجرای bytecode"] -->|"متد داغ شد"| C1["C1 + profiling<br/>سریع کامپایل می‌شود"]
  C1 -->|"profile کافی"| C2["C2<br/>بهینه‌سازی شدید + speculation"]
  C2 -->|"فرض شکست (deopt)"| I
```

## ۴. توضیح پیشرفته
**۴.۱ Speculation و Deoptimization.** C2 با فرض‌های **خوش‌بینانه** کد می‌سازد. HotSpot Glossary این فرض‌ها را **dependency** می‌نامد، مثلاً «این کلاس subclass ندارد» که dispatch متد را ساده می‌کند. اگر بعداً فرض غلط شود (مثلاً کلاس جدیدی load شود)، کد کامپایل‌شده **دور ریخته می‌شود**. به این **deoptimization** می‌گویند: تبدیل frame کامپایل‌شده به frame interpreter، یا دور ریختن nmethodی که فرض‌هایش شکسته است. معمولاً بعد از آن **دوباره کامپایل** می‌شود تا با رفتار جدید برنامه سازگار شود.

**۴.۲ OSR (On-Stack Replacement).** اگر interpreter ببیند یک متد داخل یک **loop طولانی** گیر کرده، از کامپایلر یک nmethod مخصوص می‌خواهد که **نقطه‌ی ورودش وسط همان loop** است. به این ترتیب حتی یک `main` با یک loop بزرگ هم قبل از تمام شدن کامپایل می‌شود.

**۴.۳ Code Cache.** کد کامپایل‌شده در **code cache** نگه داشته می‌شود و این حافظه خارج از heap است. طبق مستندات `java`، حداکثر پیش‌فرض با tiered compilation **240 MB** است (`-XX:ReservedCodeCacheSize`). مستندات Oracle همچنین می‌گوید code cache به سه segment تقسیم می‌شود: non-method، profiled و non-profiled.

**۴.۴ چرا benchmark دستی دروغ می‌گوید؟**
1. **بدون warm-up**: کد را در حالت interpreter یا C1 اندازه می‌گیری، نه کدی که در production اجرا می‌شود.
2. **Dead code elimination**: اگر نتیجه‌ی یک محاسبه استفاده نشود، JIT ممکن است آن را کلاً حذف کند و تو «صفر نانوثانیه» اندازه بگیری.
3. **Constant folding، OSR و profile آلوده** بین سناریوهای مختلف در یک JVM.
**JMH** (پروژه‌ی رسمی OpenJDK) «a Java harness for building, running, and analysing nano/micro/milli/macro benchmarks» است و warm-up، forkهای جدا و مصرف نتیجه (`Blackhole`) را مدیریت می‌کند.

## ۵. مثال واقعی
یک سرویس قیمت‌گذاری interfaceی به نام `DiscountRule` دارد که در مسیر داغ فقط یک پیاده‌سازی داشت. بعد از release جدید، یک rule دوم اضافه شد و latency مسیر داغ موقتاً بالا رفت تا JIT دوباره کامپایل کرد. چیزی که «باگ performance» به نظر می‌رسید، deoptimization و recompile بود. در Practice دقیقاً همین را بازسازی می‌کنی.
*(سناریوی آموزشی.)*

## ۶. Practice (۱۵ دقیقه)
### ۶.۱ JIT در عمل: [`code/JitDemo.java`](code/JitDemo.java)
```bash
javac JitDemo.java
java JitDemo
java -Xint JitDemo                      # interpreter only
java -XX:+PrintCompilation JitDemo | grep -E "JitDemo"
```
خروجی روی سیستم ما (OpenJDK 21، میکروثانیه برای هر batch):

| batch | پیش‌فرض: فقط Square | `-Xint` |
|---|---|---|
| 0 | 2,489 | 4,514 |
| 1–4 | ~1,300 | ~4,700–5,000 |
| 5 | 227 | — |
| 6–7 | **143–145** | 4,741 |
| بعد از ورود Circle: 0–2 | 1,952 → 1,590 | 6,337 (batch 0) |
| بعد از ورود Circle: 3 | **168** | — |

خلاصه: کد بعد از کامپایل کامل حدود **۱۷ برابر** سریع‌تر از batch اول و حدود **۳۳ برابر** سریع‌تر از interpreter شد. با ورود `Circle`، کد چند batch کند شد و بعد دوباره سریع شد.

بخشی از `-XX:+PrintCompilation` (ستون‌ها: زمان ms، شماره‌ی کامپایل، علامت‌ها، سطح، متد):
```
34   14 %     3       JitDemo::total @ 11 (42 bytes)
40   16 %     4       JitDemo::total @ 11 (42 bytes)
60  124       4       JitDemo::total (42 bytes)
65  145       3       JitDemo$Circle::area (14 bytes)
65  124       4       JitDemo::total (42 bytes)   made not entrant
65  146       4       JitDemo::total (42 bytes)
```
چیزی که دیدیم: `total` اول با سطح ۳ و بعد با سطح ۴ کامپایل شد. با اولین `Circle`، نسخه‌ی ۱۲۴ «made not entrant» شد (دور ریخته شد) و نسخه‌ی جدید ۱۴۶ ساخته شد. خطوطی با `%` و `@ 11` (یک bytecode index داخل loop) با تعریف **OSR** سازگارند.
> صادقانه: فرمت دقیق ستون‌های `PrintCompilation` در مستنداتی که خواندیم تعریف نشده است. تفسیر ما از «سطح ۳/۴» و «`%`» بر پایه‌ی تعریف C1، C2 و OSR در Glossary و ترتیب رویدادهاست، نه سند رسمی فرمت.

### ۶.۲ اولین benchmark با JMH (⚠️ در محیط ما اجرا نشده)
فایل: [`code/jmh/DeadCodeBenchmark.java`](code/jmh/DeadCodeBenchmark.java). چهار متد دارد: `baseline` (خالی)، `wrong` (نتیجه‌ی `Math.log` دور ریخته می‌شود)، `right` (نتیجه return می‌شود) و `rightBlackhole`.
اجرا: یک پروژه‌ی Maven بساز با dependencyهای `org.openjdk.jmh:jmh-core:1.37` و `org.openjdk.jmh:jmh-generator-annprocess:1.37` (annotation processor)، و `org.openjdk.jmh.Main` را اجرا کن. راه رسمی ساخت پروژه در [صفحه‌ی JMH](https://openjdk.org/projects/code-tools/jmh/) است.
**پیش‌بینی قبل از اجرا را بنویس:** `wrong` به `baseline` نزدیک است یا به `right`؟ چرا؟ عددها را در Journal ثبت کن. این اولین evidence پروژه‌ی performance توست.

## ۷. اشتباهات رایج
1. اندازه‌گیری با `System.nanoTime()` دور یک بار اجرا و نتیجه‌گیری.
2. benchmark متدی که نتیجه‌اش استفاده نمی‌شود (dead code).
3. خاموش کردن JIT یا tiered compilation «برای ثبات» در production.
4. فرض این‌که virtual call در Java ذاتاً کند است. JIT با profiling و inlining آن را بهینه می‌کند، مگر وقتی call site واقعاً polymorphic شود.
5. نادیده گرفتن cold start در طراحی autoscaling: instance جدید تا مدتی کندتر است.

## ۸. Trade-offها
| انتخاب | مزیت | هزینه |
|---|---|---|
| Tiered (پیش‌فرض) | startup خوب و peak خوب | CPU برای کامپایل، code cache بزرگ‌تر (240 MB در برابر 48 MB) |
| `-XX:-TieredCompilation` | code cache کوچک‌تر | warm-up کندتر |
| Speculation در C2 | کد خیلی سریع برای رفتار رایج | هزینه‌ی deopt و recompile وقتی رفتار عوض شود |
| warm-up قبل از ورود traffic | latency پایدار از اولین request | پیچیدگی deploy و startup طولانی‌تر |

## ۹. تمرین (۱۰ دقیقه)
> در `JitDemo` به‌جای ۲ نوع، ۴ نوع `Shape` به آرایه‌ی mixed اضافه کن (مثلاً `Triangle` و `Rect`).
> (۱) پیش‌بینی کن زمان batchهای آخر نسبت به حالت ۲ نوعی چه تغییری می‌کند، بعد اجرا کن.
> (۲) نتیجه را با مفهوم «speculation بر اساس profile» توضیح بده. (برای عدد دقیق، تفسیرت را «فرضیه» بنویس، نه حقیقت.)

## ۱۰. Quiz
1. با tiered compilation، چه کسی profiling جمع می‌کند؟ (a) فقط interpreter (b) کد کامپایل‌شده‌ی C1 (c) GC (d) class loader
2. Deoptimization یعنی: (a) حذف متد از class (b) دور ریختن کد کامپایل‌شده‌ای که فرض‌هایش شکسته و برگشت به حالت کم‌بهینه‌تر (c) GC روی code cache (d) خاموش کردن JIT
3. OSR برای چه وضعیتی است؟ (a) متدی که خیلی کوچک است (b) متدی که داخل یک loop طولانی گیر کرده (c) متد native (d) static initializer
4. حداکثر پیش‌فرض code cache با tiered compilation؟ (a) 48 MB (b) 240 MB (c) 1/4 حافظه (d) نامحدود
5. **(باز)** چرا متد `wrong` در `DeadCodeBenchmark` ممکن است تقریباً همان زمان `baseline` را نشان بدهد؟

<details><summary>کلید پاسخ</summary>

1. **b**: «client compiler to generate compiled versions of methods that collect profiling information about themselves».
2. **b**: Glossary: «discarding of an nmethod whose dependencies… have been broken».
3. **b**: Glossary: interpreter «discovers that a method is looping».
4. **b**: `-XX:ReservedCodeCacheSize`: 240 MB؛ بدون tiered: 48 MB.
5. نتیجه‌ی `Math.log` استفاده نمی‌شود و `log` اثر جانبی ندارد، پس JIT مجاز است آن را حذف کند (dead code elimination). return کردن یا `Blackhole.consume` جلوی این را می‌گیرد. اجرا کن و ببین آیا واقعاً چنین است.
</details>

## ۱۱. سؤال‌های مصاحبه
1. JIT در HotSpot چطور تصمیم می‌گیرد چه چیزی را کامپایل کند؟ C1 و C2 چه فرقی دارند؟
2. deoptimization چیست؟ یک سناریوی واقعی بگو.
3. چرا JMH لازم است؟ سه دام microbenchmark دستی را نام ببر.
4. «سرویس بعد از deploy تا ۲ دقیقه کند است.» علت‌های محتمل و راه‌حل‌ها؟
5. inlining چیست و چرا مهم‌ترین بهینه‌سازی JIT شناخته می‌شود؟ (سؤال باز؛ ادعای «مهم‌ترین» را با منبع بسنج، نه حفظ.)

## ۱۲. منابع (خوانده‌شده)
- *Java Virtual Machine Technology Overview* (JDK 25): https://docs.oracle.com/en/java/javase/25/vm/java-virtual-machine-technology-overview.html
- *Java HotSpot VM Performance Enhancements* (Tiered Compilation، Segmented Code Cache): https://docs.oracle.com/en/java/javase/25/vm/java-hotspot-virtual-machine-performance-enhancements.html
- *Ergonomics* (JDK 25): https://docs.oracle.com/en/java/javase/25/gctuning/ergonomics.html
- HotSpot Glossary (C1، C2، deoptimization، dependency، OSR، nmethod): https://openjdk.org/groups/hotspot/docs/HotSpotGlossary.html
- *The java Command* (`-XX:+PrintCompilation`، `-XX:ReservedCodeCacheSize`، `-XX:-TieredCompilation`): https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html
- JMH: https://openjdk.org/projects/code-tools/jmh/

## ۱۳. نکات کلیدی
- Interpreter → C1 (profiling) → C2 (speculation). فقط کد داغ کامپایل می‌شود.
- فرض‌های C2 ممکن است بشکنند: deopt و recompile. این را در `PrintCompilation` با «made not entrant» دیدی.
- کد سرد ≠ کد production. benchmark بدون warm-up و بدون مصرف نتیجه بی‌ارزش است. از JMH استفاده کن.

## ۱۴. Journal
- جدول batchها روی سیستم من: …
- پیش‌بینی و نتیجه‌ی JMH: …
- اعتمادبه‌نفس (۱ تا ۵): …
