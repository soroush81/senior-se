---
id: m01-w01-d03
title: "Day 3 — Garbage Collection: Generational Hypothesis، G1 و ZGC"
kind: CORE
status: VALIDATED
statusNote: "منابع خوانده و کد اجرا شده؛ هنوز بازبینی انسانی نشده"
difficulty: 3
minutes: 60
topics: [java.garbage-collection]
code: [code/GcDemo.java]
references:
  - {title: "HotSpot GC Tuning Guide (JDK 25) — Garbage Collector Implementation", url: https://docs.oracle.com/en/java/javase/25/gctuning/garbage-collector-implementation.html}
  - {title: "Available Collectors", url: https://docs.oracle.com/en/java/javase/25/gctuning/available-collectors.html}
  - {title: "Ergonomics", url: https://docs.oracle.com/en/java/javase/25/gctuning/ergonomics.html}
  - {title: "Garbage-First (G1) Garbage Collector", url: https://docs.oracle.com/en/java/javase/25/gctuning/garbage-first-g1-garbage-collector1.html}
  - {title: "JEP 439: Generational ZGC", url: https://openjdk.org/jeps/439}
  - {title: "JEP 474: ZGC: Generational Mode by Default", url: https://openjdk.org/jeps/474}
  - {title: "JEP 490: ZGC: Remove the Non-Generational Mode", url: https://openjdk.org/jeps/490}
  - {title: "The java Command (-Xlog)", url: https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html}
---
# Day 3 — Garbage Collection: Generational Hypothesis، G1 و ZGC

**ماه ۱ · هفته ۱ · روز ۳** · سختی: ۳ از ۵ · زمان: ۶۰ دقیقه · Competency: CS، Java، Performance

| Review | Lesson | Practice | Exercise | Quiz | Journal |
|---|---|---|---|---|---|
| ۵ | ۲۰ | ۱۵ | ۱۰ | ۵ | ۵ |

---

## ۰. Review (۵ دقیقه)
1. HotSpot با یک object در حالت NoEscape چه می‌کند؟
2. اندازه‌ی `Point(int x, int y)` در اندازه‌گیری دیروز چند بایت بود و چرا؟
3. چرا `-Xmx` کمی بالای ۳۲ گیگابایت ممکن است بد باشد؟

<details><summary>جواب‌ها</summary>

1. allocation را حذف می‌کند (scalar replacement). stack allocation نمی‌کند.
2. ۲۴ بایت: header حدود ۱۲ بایت + ۸ بایت field، گرد شده به مضرب ۸.
3. Compressed Oops فقط برای heap کمتر از حدود ۳۲ گیگابایت فعال است. بالاتر از آن referenceها ۶۴ بیتی می‌شوند.
</details>

## ۱. اهداف یادگیری
- تعریف «garbage» از نظر JVM و **weak generational hypothesis** را توضیح بدهی.
- چهار collector اصلی HotSpot (Serial، Parallel، G1، ZGC) و موقعیت مناسب هرکدام را بدانی.
- معیارهای **Throughput**، **Latency (pause)** و **Footprint** و trade-off بینشان را توضیح بدهی.
- GC log (`-Xlog:gc`) را بخوانی: نوع collection، حافظه‌ی قبل و بعد، و مدت pause.
- بدانی چرا collector را **بعد از اندازه‌گیری** انتخاب می‌کنی، نه از روی شهرت.

## ۲. چرا مهم است؟
- p99 latency یک API می‌تواند به‌خاطر GC pause خراب شود، حتی وقتی CPU و DB سالم‌اند.
- انتخاب اشتباه collector یا heap خیلی کوچک باعث «allocation stall» یا Full GC می‌شود. در Practice دقیقاً همین را می‌بینی.
- در مصاحبه‌ی Senior معمولاً می‌پرسند: «سرویس شما pauseهای ۲ ثانیه‌ای دارد. از کجا شروع می‌کنید؟»

## ۳. توضیح پایه
**Garbage چیست؟** طبق راهنمای GC اوراکل، object وقتی garbage است که **از هیچ reference یک object زنده‌ی دیگر در برنامه قابل دسترسی نباشد**. روش ساده این است که هر بار همه‌ی objectهای reachable را پیمایش کنیم. هزینه‌ی این روش با تعداد objectهای زنده متناسب است و برای برنامه‌های بزرگ عملی نیست.

**Weak generational hypothesis:** طبق همان راهنما، **بیشتر objectها عمر کوتاهی دارند** («die young»). مثلاً iteratorها اغلب فقط در طول یک loop زنده‌اند. بنابراین heap به **generation**ها تقسیم می‌شود:
- **Young generation**: بیشتر objectها اینجا ساخته می‌شوند و بیشترشان همین‌جا می‌میرند.
- وقتی young پر شود، یک **minor collection** فقط young را جمع می‌کند. هزینه‌اش تقریباً با **تعداد objectهای زنده** متناسب است، پس young پر از objectهای مرده خیلی سریع جمع می‌شود.
- objectهایی که زنده می‌مانند به‌مرور به **old generation** منتقل می‌شوند. وقتی old پر شود، collection بزرگ‌تر و معمولاً کندتری لازم است.

**معیارها** (طبق راهنمای GC):
- **Throughput**: درصد زمانی که در درازمدت صرف GC **نمی‌شود**.
- **Latency**: پاسخ‌گویی برنامه. GC pause مستقیماً روی آن اثر دارد.
- **Footprint**: working set پروسس (صفحه‌ها و cache lineها).

انتخاب اندازه‌ی هر generation یک trade-off بین این معیارهاست.

## ۴. توضیح پیشرفته
**۴.۱ Collectorها** (طبق *Available Collectors* در JDK 25):

| Collector | ویژگی | مناسب برای | فلگ |
|---|---|---|---|
| **Serial** | یک thread برای همه‌ی کار GC | ماشین تک‌پردازنده یا داده‌ی کوچک (تا حدود ۱۰۰ MB) | `-XX:+UseSerialGC` |
| **Parallel** («throughput collector») | generational، با چند thread | داده‌ی متوسط تا بزرگ، وقتی pause یک ثانیه یا بیشتر قابل‌قبول است | `-XX:+UseParallelGC` |
| **G1** | «mostly concurrent»، هدف pause با احتمال بالا همراه throughput بالا | **پیش‌فرض روی بیشتر سخت‌افزارها** | `-XX:+UseG1GC` |
| **ZGC** | pause حداکثر **زیر یک میلی‌ثانیه** به قیمت کمی throughput؛ pause مستقل از اندازه‌ی heap؛ از چند صد MB تا 16 TB | latency خیلی پایین | `-XX:+UseZGC` |

توصیه‌ی رسمی: **اگر نیاز سخت‌گیرانه‌ای به pause نداری، اول بگذار JVM خودش انتخاب کند.** اگر لازم شد اندازه‌ی heap را تنظیم کن، و فقط بعد از آن collector را عوض کن. طبق *Ergonomics*، روی ماشین server-class (دو پردازنده یا بیشتر و حداقل 1792 MB حافظه) پیش‌فرض‌ها این‌هاست: G1، initial heap برابر **۱/۶۴** و maximum heap برابر **۱/۴** حافظه‌ی فیزیکی.

**۴.۲ G1 از نزدیک:** G1 heap را به **regionهای هم‌اندازه** تقسیم می‌کند. region واحد allocation و بازپس‌گیری است و هر region در هر لحظه خالی است یا به young یا old تعلق دارد. G1 یک collector **generational، incremental، parallel، mostly concurrent، stop-the-world و evacuating** است که در هر pause هدف زمانی را پایش می‌کند. پیش‌فرض هدف pause برابر `-XX:MaxGCPauseMillis=200` است.
- کار سنگینِ کل heap (مثل global marking) به‌صورت concurrent با برنامه انجام می‌شود.
- **Mixed collection**: بعد از marking، G1 علاوه بر young، بخشی از regionهای old را هم evacuate می‌کند. این کار ادامه پیدا می‌کند تا evacuate کردن old دیگر ارزش نداشته باشد.
- اگر حافظه در حین marking تمام شود، G1 به‌عنوان آخرین راه یک **Full GC** (فشرده‌سازی کامل و stop-the-world) انجام می‌دهد.
- **Humongous object**: objectی که اندازه‌اش حداقل **نصف یک region** است. در regionهای پیوسته‌ی old generation قرار می‌گیرد. آرایه‌های بزرگ را به همین دلیل باید جدی گرفت.

**۴.۳ ZGC و Generational ZGC:** JEP 439 در **JDK 21** حالت generational را به ZGC اضافه کرد. هدفش جمع‌آوری مکررتر objectهای جوان بود، با هدف اعلام‌شده‌ی «Lower risks of allocation stalls». JEP 474 در **JDK 23** این حالت را **پیش‌فرض** کرد و JEP 490 در **JDK 24** حالت non-generational را **حذف** کرد. در JDK 21 (همان نسخه‌ی محیط ما)، ZGC بدون `-XX:+ZGenerational` هنوز non-generational است. نتیجه‌اش را در Practice می‌بینی.

## ۵. مثال واقعی
یک سرویس با `-Xmx` کوچک و ZGC (چون «ZGC = latency پایین») گاهی چند میلی‌ثانیه **Allocation Stall** دارد. دلیلش این است که ZGC کارش را concurrent انجام می‌دهد و برای کار به **headroom** نیاز دارد. وقتی allocation rate از سرعت بازپس‌گیری حافظه جلو بزند، thread برنامه منتظر می‌ماند. راه‌حل معمولاً **heap بزرگ‌تر** یا **generational mode** است (پیش‌فرض از JDK 23)، نه تعویض کورکورانه‌ی collector.
*(سناریوی آموزشی که با اجرای Practice بازسازی شده است.)*

## ۶. Practice (۱۵ دقیقه)
فایل: [`code/GcDemo.java`](code/GcDemo.java). در یک حلقه ۲ میلیون آرایه‌ی موقت ۱ KB می‌سازد و هر ۱۰۰۰ دور یک آرایه‌ی ۱۶ KB را نگه می‌دارد (در مجموع حدود ۳۱ MB زنده).
```bash
javac GcDemo.java
java -XX:+UseSerialGC   -Xmx256m -Xlog:gc GcDemo
java -XX:+UseParallelGC -Xmx256m -Xlog:gc GcDemo
java -XX:+UseG1GC       -Xmx256m -Xlog:gc GcDemo
java -XX:+UseZGC        -Xmx256m -Xlog:gc GcDemo
java -XX:+UseZGC -XX:+ZGenerational -Xmx256m -Xlog:gc GcDemo   # JDK 21 only; default from JDK 23
```
خروجی روی سیستم ما (OpenJDK 21؛ عددها روی سیستم تو فرق می‌کنند):

| Collector | تعداد GC | نمونه‌ی خط log | زمان کل |
|---|---|---|---|
| Serial | 35 | `Pause Young (Allocation Failure) 88M->32M(206M) 1.753ms` | 397 ms |
| Parallel | 28 | `Pause Young (Allocation Failure) 106M->32M(222M) 0.772ms` | 339 ms |
| G1 | 18 | `Pause Young (Normal) (G1 Evacuation Pause) 155M->32M(225M) 3.866ms` | 389 ms |
| ZGC (non-generational، JDK 21) | 9 | `Allocation Stall (main) 6.276ms`، **۱۰ خط Stall** | 351 ms |
| ZGC + `-XX:+ZGenerational` | 20 | `Minor Collection (Allocation Rate) 172M(67%)->66M(26%)`، **۰ Stall** | 348 ms |

خواندن یک خط: `GC(34) Pause Young (Allocation Failure) 88M->32M(206M) 1.753ms` یعنی collection شماره‌ی ۳۴ از نوع young بوده و چون young پر شده رخ داده است. حافظه‌ی استفاده‌شده از ۸۸ به ۳۲ مگابایت رسیده، اندازه‌ی کل heap ۲۰۶ مگابایت است، و برنامه ۱.۷۵ میلی‌ثانیه متوقف بوده است.
**مشاهده:** بعد از هر collection حدود ۳۲ مگابایت می‌ماند. این همان داده‌ی long-lived است. بقیه‌ی allocationها در young مرده‌اند (weak generational hypothesis در عمل).

## ۷. اشتباهات رایج
1. «ZGC همیشه بهتر است.» ZGC برای latency بهینه شده و به قیمت کمی throughput کار می‌کند. با heap کم، allocation stall دارد.
2. تنظیم ده‌ها فلگ GC قبل از اندازه‌گیری. توصیه‌ی رسمی این است: اول پیش‌فرض‌ها، بعد اندازه‌ی heap، بعد collector.
3. نگاه کردن فقط به میانگین pause. latency را با p99 یا max و در طول زمان بسنج.
4. نادیده گرفتن humongous allocation در G1 (آرایه‌ها یا bufferهای خیلی بزرگ).
5. مقایسه‌ی collectorها با یک اجرای کوتاه. Practice ما برای **دیدن رفتار** است، نه benchmark (روز ۵).

## ۸. Trade-offها
| انتخاب | به‌دست می‌آوری | از دست می‌دهی |
|---|---|---|
| Parallel | throughput بالا | pauseهای بلندتر |
| G1 (پیش‌فرض) | تعادل pause و throughput با تنظیم کم | پیچیدگی؛ هدف pause «با احتمال بالا» است، تضمین نیست |
| ZGC | pause زیر ۱ ms و مستقل از اندازه‌ی heap | کمی throughput؛ نیاز به headroom |
| young generation بزرگ‌تر | minor GC کمتر | pauseهای young احتمالاً طولانی‌تر و حافظه‌ی بیشتر |

## ۹. تمرین (۱۰ دقیقه)
> یک API پرداخت با G1 و `-Xmx4g` اجرا می‌شود. p50 برابر ۲۰ ms است ولی p99 گاهی به ۹۰۰ ms می‌رسد و GC log چند `Pause Full` نشان می‌دهد.
> (۱) سه فرضیه برای علت Full GC بنویس (با استفاده از درس امروز).
> (۲) برای تأیید یا رد هر فرضیه چه داده‌ای جمع می‌کنی؟
> (۳) چرا «فوراً به ZGC سوییچ کنیم» پاسخ کامل نیست؟

## ۱۰. Quiz
1. هزینه‌ی minor collection تقریباً با چه چیزی متناسب است؟ (a) اندازه‌ی heap (b) تعداد objectهای زنده‌ی young (c) تعداد threadها (d) تعداد کلاس‌ها
2. collector پیش‌فرض روی بیشتر سخت‌افزارها در JDK 25؟ (a) Serial (b) Parallel (c) G1 (d) ZGC
3. در G1، humongous object چیست؟ (a) objectی که حداقل نصف یک region است (b) هر آرایه (c) objectی در old (d) objectی که بیش از ۱۰ GC زنده مانده
4. از کدام JDK حالت generational پیش‌فرض ZGC شد؟ (a) 17 (b) 21 (c) 23 (d) 25
5. **(باز)** در Practice، چرا بعد از هر GC حدود ۳۲ MB باقی می‌ماند و این چه چیزی را درباره‌ی weak generational hypothesis نشان می‌دهد؟

<details><summary>کلید پاسخ</summary>

1. **b**: «proportional to the number of live objects being collected».
2. **c**: G1 «selected by default on most hardware and operating system configurations».
3. **a**: «objects larger or equal the size of half a region».
4. **c**: JEP 474 (Release 23). JEP 439 در 21 آن را اضافه کرد؛ JEP 490 در 24 حالت قدیمی را حذف کرد.
5. ۳۲ MB همان آرایه‌هایی است که در `longLived` نگه داشته شده‌اند (حدود ۲۰۰۰ × ۱۶ KB). بقیه، یعنی حدود ۲ GB آرایه‌ی ۱ KB موقت، در young مرده‌اند و ارزان جمع شده‌اند.
</details>

## ۱۱. سؤال‌های مصاحبه
1. weak generational hypothesis چیست و GCهای HotSpot چطور از آن استفاده می‌کنند؟
2. G1 و ZGC را مقایسه کن. کی کدام را انتخاب می‌کنی؟
3. یک خط GC log را بخوان و توضیح بده.
4. سرویس شما pauseهای ۲ ثانیه‌ای دارد. گام‌به‌گام چه می‌کنی؟
5. throughput، latency و footprint را تعریف کن و یک trade-off واقعی بین آن‌ها بگو.

## ۱۲. منابع (خوانده‌شده)
- *HotSpot GC Tuning Guide* (JDK 25) — Garbage Collector Implementation: https://docs.oracle.com/en/java/javase/25/gctuning/garbage-collector-implementation.html
- Available Collectors: https://docs.oracle.com/en/java/javase/25/gctuning/available-collectors.html
- Ergonomics: https://docs.oracle.com/en/java/javase/25/gctuning/ergonomics.html
- Garbage-First (G1) Garbage Collector: https://docs.oracle.com/en/java/javase/25/gctuning/garbage-first-g1-garbage-collector1.html
- JEP 439 Generational ZGC: https://openjdk.org/jeps/439 · JEP 474: https://openjdk.org/jeps/474 · JEP 490: https://openjdk.org/jeps/490
- *The java Command* (`-Xlog`): https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html

## ۱۳. نکات کلیدی
- Garbage = غیرقابل‌دسترس از objectهای زنده. بیشتر objectها جوان می‌میرند، پس GC generational است.
- Serial (کوچک)، Parallel (throughput)، **G1 (پیش‌فرض و متعادل)**، ZGC (pause زیر ۱ ms).
- اول پیش‌فرض‌ها، بعد اندازه‌ی heap، بعد collector. همیشه با log و اندازه‌گیری.
- ZGC به headroom نیاز دارد. حالت generational از JDK 23 پیش‌فرض است.

## ۱۴. Journal
- جدول نتایج Practice روی سیستم من: …
- کدام collector برای سرویس فعلی کار من مناسب است و چرا؟
- چه چیزی هنوز مبهم است؟ اعتمادبه‌نفس (۱ تا ۵): …
