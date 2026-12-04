---
id: m01-w01-d07
title: "Day 7 — مرور هفته ۱ و Weekly Assessment"
kind: REVIEW
status: VALIDATED
statusNote: "مرور هفته؛ ادعای تازه‌ای ندارد و به درس‌های همین هفته ارجاع می‌دهد"
difficulty: 2
minutes: 60
topics: []
code: []
references: []
---
# Day 7 — مرور هفته ۱ و Weekly Assessment

**ماه ۱ · هفته ۱ · روز ۷ (Review / Buffer)** · زمان: ۶۰ دقیقه
اگر روزی از این هفته را از دست داده‌ای، **اول همان را تمام کن**؛ این روز برای جبران هم است. بعد هر قدر وقت ماند، از این صفحه ادامه بده.

| بخش | زمان |
|---|---|
| Active recall (فلش‌کارت) | ۱۵ |
| Weekly assessment | ۳۰ |
| مرور اشتباه‌ها و self-assessment | ۱۰ |
| برنامه‌ی هفته‌ی بعد | ۵ |

---

## ۱. Active Recall (۱۵ دقیقه)
هر سؤال را **بدون نگاه** جواب بده (بلند بگو یا بنویس)، بعد جواب را باز کن و به خودت نمره بده: **Again / Hard / Good / Easy**. کارت‌های Again و Hard را روی کاغذ علامت بزن. وقتی اپلیکیشن آماده شد، همین‌ها وارد سیستم Spaced Repetition می‌شوند.

<details><summary>۱. Data areaهای shared و per-thread؟</summary>Shared: Heap، Method Area (همراه run-time constant pool). Per-thread: pc register، JVM stack، (معمولاً) native method stack.</details>

<details><summary>۲. محتوای یک Frame؟</summary>Local variable array، operand stack، و reference به run-time constant pool کلاس متد جاری. با هر invocation ساخته می‌شود و فقط مال همان thread است.</details>

<details><summary>۳. StackOverflowError در برابر OutOfMemoryError برای stack؟</summary>SOE: stack بیش از حد مجاز لازم شود. OOME: گسترش stack یا ساخت stack برای thread جدید حافظه نداشته باشد.</details>

<details><summary>۴. HotSpot با object در حالت NoEscape چه می‌کند؟</summary>allocation را حذف می‌کند (scalar replacement). stack allocation نمی‌کند.</details>

<details><summary>۵. اندازه‌ی Point(int,int) و دلیلش؟</summary>۲۴ بایت (اندازه‌گیری‌شده): header حدود ۱۲ بایت + ۸ بایت field = ۲۰، گرد شده به مضرب ۸.</details>

<details><summary>۶. Compressed Oops تا چه heapی و چرا؟</summary>حدود ۳۲ گیگابایت: offset سی‌ودوبیتی × ۸ (objectها 8-byte aligned هستند).</details>

<details><summary>۷. Weak generational hypothesis؟</summary>بیشتر objectها جوان می‌میرند، پس young generation زیاد و ارزان جمع می‌شود.</details>

<details><summary>۸. چهار collector و کاربرد هرکدام؟</summary>Serial (داده‌ی کوچک یا تک‌پردازنده)، Parallel (throughput)، G1 (پیش‌فرض و متعادل، هدف pause ۲۰۰ ms)، ZGC (pause زیر ۱ ms، نیاز به headroom).</details>

<details><summary>۹. Humongous object در G1؟</summary>objectی با اندازه‌ی حداقل نصف یک region؛ در regionهای پیوسته‌ی old generation قرار می‌گیرد.</details>

<details><summary>۱۰. مراحل class loading؟</summary>Loading → Linking (Verification، Preparation، Resolution) → Initialization (`<clinit>`).</details>

<details><summary>۱۱. چه چیزی initialization را trigger می‌کند؟</summary>`new`، static method، مقداردهی به static field، استفاده از static field غیر constant (JLS §12.4.1).</details>

<details><summary>۱۲. هویت class در runtime؟</summary>(binary name، defining loader).</details>

<details><summary>۱۳. Tiered compilation در یک جمله؟</summary>C1 کد سریع با profiling می‌سازد؛ C2 بعداً با profile کامل، کد شدیداً بهینه و speculative می‌سازد.</details>

<details><summary>۱۴. Deoptimization؟</summary>دور ریختن کد کامپایل‌شده‌ای که فرض‌هایش (dependencies) شکسته است و برگشت به حالت کم‌بهینه‌تر، معمولاً با recompile بعدی.</details>

<details><summary>۱۵. سه دام microbenchmark دستی؟</summary>بدون warm-up، dead code elimination، آلودگی profile/OSR در یک JVM (به همین دلیل JMH چند fork جدا اجرا می‌کند).</details>

## ۲. Weekly Assessment (۳۰ دقیقه)
### بخش A: چندگزینه‌ای (۱۰ دقیقه، ۸ سؤال)
1. کدام **per-thread** نیست؟ (a) pc register (b) JVM stack (c) Method Area (d) native method stack
2. فیلد `int count` در یک object کجاست؟ (a) Frame (b) heap داخل object (c) Metaspace (d) operand stack
3. در HotSpot JDK 25، Compact Object Headers: (a) پیش‌فرض (b) product ولی غیرپیش‌فرض (c) experimental (d) حذف‌شده
4. معیار «درصد زمانی که در درازمدت صرف GC نمی‌شود»؟ (a) latency (b) footprint (c) throughput (d) promptness
5. در Practice روز ۳، ZGC non-generational با heap ۲۵۶ MB چه مشکلی نشان داد؟ (a) Full GC (b) Allocation Stall (c) OOME (d) هیچ
6. ClassLoader والدِ AppClassLoader؟ (a) Bootstrap (b) Platform (c) null (d) خودش
7. خواندن یک `static final String X = "a";` از کلاس C: (a) C را initialize می‌کند (b) نمی‌کند (c) C را unload می‌کند (d) VerifyError
8. «made not entrant» در `PrintCompilation` در Practice روز ۵ بعد از چه اتفاقی ظاهر شد؟ (a) GC (b) ورود نوع جدید `Circle` به call site (c) پایان برنامه (d) class unloading

<details><summary>کلید A</summary>1-c · 2-b · 3-b · 4-c · 5-b · 6-b · 7-b · 8-b</details>

### بخش B: سؤال باز (۱۰ دقیقه، حداکثر ۲۰۰ کلمه)
> یک سرویس Spring Boot روی Kubernetes با limit حافظه‌ی ۲ GB مرتب با OOMKilled متوقف می‌شود، در حالی که `-Xmx1800m` تنظیم شده و heap usage در monitoring هیچ‌وقت بالای ۱.۲ GB نمی‌رود.
> با استفاده از data areaهای این هفته توضیح بده حافظه‌ی دیگر کجا ممکن است مصرف شود (حداقل ۴ مورد) و اولین قدم‌هایت برای تشخیص چیست.

<details><summary>نکات مورد انتظار (بعد از نوشتن باز کن)</summary>

- حافظه‌ی پروسس = heap + **غیر heap**: Metaspace (class metadata، پیش‌فرض نامحدود)، **thread stackها** (`-Xss` × تعداد threadها)، **code cache** (تا 240 MB با tiered)، و ساختارهای داخلی GC و حافظه‌ی native دیگر.
- `-Xmx1800m` در container ۲ GB تقریباً جایی برای غیر heap باقی نمی‌گذارد. این خودِ مشکل طراحی است.
- قدم‌ها: اندازه‌گیری Metaspace و تعداد threadها، بررسی `-Xlog:class+load` برای class leak، کم کردن `-Xmx` یا تعیین `-XX:MaxMetaspaceSize` تا خطا داخل JVM و قابل‌تشخیص رخ بدهد.
- پیشرفته (هفته‌ی ۳ و ماه ۸): ابزارهای native memory tracking و تنظیمات JVM برای container. منابع رسمی‌اش را بعداً می‌خوانیم.
</details>

### بخش C: تحلیل log (۱۰ دقیقه)
```
[0.398s][info][gc] GC(16) Pause Young (Normal) (G1 Evacuation Pause) 151M->30M(225M) 2.153ms
[0.418s][info][gc] GC(17) Pause Young (Normal) (G1 Evacuation Pause) 155M->32M(225M) 3.866ms
```
> (۱) هر بخش خط دوم را توضیح بده. (۲) بین دو collection تقریباً چند MB در چند میلی‌ثانیه allocate شده است؟ allocation rate را حساب کن. (۳) چرا حافظه‌ی بعد از GC بین ۳۰ و ۳۲ MB ثابت مانده است؟

<details><summary>کلید C</summary>

(۱) collection شماره‌ی ۱۷، young، نوع Normal، علت G1 Evacuation Pause؛ استفاده از ۱۵۵ به ۳۲ MB رسیده؛ اندازه‌ی heap ۲۲۵ MB؛ pause برابر ۳.۸۷ ms.
(۲) بعد از GC(16)، ۳۰ MB ماند و قبل از GC(17)، ۱۵۵ MB بود: حدود **۱۲۵ MB در حدود ۲۰ ms** ≈ **۶ GB/s**. عدد بالا به‌خاطر حلقه‌ی allocation خالص در demo است.
(۳) این داده‌ی long-lived است (`longLived`، حدود ۳۱ MB). بقیه‌ی allocationها در young مرده‌اند.
</details>

## ۳. مرور اشتباه‌ها و Self-assessment (۱۰ دقیقه)
- همه‌ی جواب‌های غلط این هفته را فهرست کن و برای هرکدام بنویس **کدام مفهوم** را اشتباه فهمیده بودی (نه فقط جواب درست).
- برای هر موضوع از ۱ تا ۵ به خودت نمره بده (این فقط یک signal با وزن کم است؛ evidence اصلی quizها و تمرین‌هاست):

| موضوع | ۱ تا ۵ |
|---|---|
| JVM Run-Time Data Areas | |
| Heap/Stack و Object Layout | |
| Escape Analysis | |
| GC و انتخاب collector | |
| Class Loading | |
| JIT و benchmarking | |
| Estimation | |

## ۴. هفته‌ی بعد (۵ دقیقه)
**هفته ۲: Java Memory Model & Concurrency I.** Processes vs Threads، Java Memory Model (happens-before، `volatile`)، Locks، Atomic و CAS، Executors و Thread Pools، و Lab دوم: Capacity estimation برای یک API.
اگر موضوعی امروز Again یا Hard شد، ۵ دقیقه‌ی اول هر روز هفته‌ی بعد برای همان است.

## Journal هفته
- مهم‌ترین چیزی که این هفته یاد گرفتم: …
- چیزی که هنوز مطمئن نیستم: …
- برنامه‌ی ۶۰ دقیقه در روز واقع‌بینانه بود؟ کجا بیشتر یا کمتر طول کشید؟
