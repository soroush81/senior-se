# نقشه‌ی راه ۱۲ ماهه — Engineering Growth Academy

> این نسخه‌ی پیشنهادی **syllabus** است (سطح ماه/هفته/جلسه). محتوای کامل هر درس (۱۳ بخش، کد، Diagram، Quiz)
> بعد از تأیید، به‌صورت curriculum-as-code در `curriculum/*.yaml` نوشته و با pipeline اعتبارسنجی تولید می‌شود.

## ساختار زمانی
- **۵۲ هفته**، هر هفته ۷ روز × ۶۰ دقیقه:
  - روز ۱ تا ۵: **Core Session** (درس عمیق طبق قالب روزانه: Review ۵ / Lesson ۲۰ / Practice ۱۵ / Exercise ۱۰ / Quiz ۵ / Journal ۵)
  - روز ۶: **Lab Session** — تمرین System Design یا Architecture (از هفته‌ی اول؛ چون System Design اولویت اول است)
  - روز ۷: **Review / Buffer** — Spaced Repetition، جبران جلسه‌ی جاافتاده، Weekly Assessment کوتاه
- جمع: ۲۶۰ Core + ۵۲ Lab + ۵۲ Review = ۳۶۴ جلسه ≈ ۳۶۵ ساعت.
- **تغییر نسبت به prompt اصلی:** ۱۵ Case Study ماه ۶ در یک ماه جا نمی‌شود؛ ۲ مورد قبل از ماه ۶ و ۶ مورد بعد از آن
  در Lab Sessionها آمده‌اند. همه‌ی ۱۵ مورد پوشش داده می‌شوند.
- هر Case Study در Lab با همان ۱۱ مرحله‌ی System Design Lab انجام می‌شود (گاهی در ۲ جلسه).

| ماه | عنوان | هفته‌ها | سطح هدف در پایان ماه (حداقل) |
|---|---|---|---|
| 1 | Advanced CS Foundations | 1–4 | CS ≥ 2.5، Java ≥ 2.5 |
| 2 | Advanced Java & Spring Boot | 5–9 | Java ≥ 3، Spring ≥ 3 |
| 3 | Database Engineering | 10–13 | Databases ≥ 3 |
| 4 | Software Architecture | 14–18 | Architecture ≥ 3 |
| 5 | Distributed Systems | 19–22 | Distributed ≥ 3 |
| 6 | Advanced System Design | 23–27 | System Design ≥ 3 |
| 7 | Messaging, EDA, Microservices | 28–31 | Distributed ≥ 3.5، Architecture ≥ 3.5 |
| 8 | Cloud, DevOps, Infrastructure | 32–35 | Infrastructure ≥ 3 |
| 9 | Reliability, Performance, Security | 36–39 | Performance ≥ 3، Security ≥ 3 |
| 10 | System Design & Architecture Mastery | 40–43 | System Design ≥ 4، Architecture ≥ 4 |
| 11 | Senior Engineer & Tech Lead Skills | 44–47 | Leadership ≥ 3 |
| 12 | Capstone & Final Evaluation | 48–52 | ارزیابی نهایی مبتنی بر شواهد |

سطح‌ها فقط وقتی به‌دست می‌آیند که Gateهای [مدل Competency](../architecture/ADAPTIVE_LEARNING_DESIGN.md) پاس شوند.

---

## ماه ۱ — Advanced Computer Science Foundations (هفته ۱–۴)
**اهداف:** فهم عمیق اجرای کد Java روی JVM و سیستم‌عامل؛ مدل حافظه و Concurrency؛ شبکه از TCP تا HTTPS.
**پیش‌نیاز:** Java پایه، تجربه‌ی Spring Boot. (Diagnostic Quiz در روز ۰ نقاط قوی را fast-track می‌کند.)

### هفته ۱ — JVM Internals (جلسه‌به‌جلسه، نمونه‌ی سطح جزئیات)
| روز | موضوع | خروجی عملی |
|---|---|---|
| 1 | JVM Architecture: ClassLoader subsystem، Runtime Data Areas، Execution Engine | رسم Diagram اجزای JVM؛ اجرای `java -Xlog:class+load` |
| 2 | Heap vs Stack، Object layout، Escape Analysis | آزمایش StackOverflowError/OutOfMemoryError کنترل‌شده |
| 3 | Garbage Collection: Generational hypothesis، G1، ZGC؛ GC logs | خواندن GC log با `-Xlog:gc*` و تحلیل pause |
| 4 | Class Loading: delegation model، custom ClassLoader، class unloading | نوشتن یک ClassLoader ساده |
| 5 | JIT Compilation: interpreter، C1/C2، tiered compilation، deoptimization؛ چرا microbenchmark بدون JMH غلط است | اولین benchmark با JMH |
| 6 | **Lab:** Back-of-the-envelope estimation (QPS، storage، bandwidth) — تمرین‌های کوتاه | ۵ تخمین با استدلال |
| 7 | Review + Weekly Quiz | — |

### هفته ۲ — Java Memory Model & Concurrency I
1. Processes vs Threads، Context Switch، CPU Scheduling (OS view) ۲. Java Memory Model: happens-before، visibility، `volatile`
۳. Locks & Synchronization: `synchronized`، `ReentrantLock`، `ReadWriteLock`، deadlock/livelock ۴. Atomic classes، CAS، contention
۵. Executors & Thread Pools: sizing، queues، rejection policies · **Lab:** Capacity estimation برای یک API ساده · Review

### هفته ۳ — Concurrency II & Operating Systems
1. `CompletableFuture`: composition، error handling، thread-pool pitfalls ۲. Virtual Threads: mounting/pinning، کی مفیدند و کی نه
۳. Concurrent Collections internals (`ConcurrentHashMap`) ۴. OS: memory management، virtual memory، page cache، file I/O، syscalls
۵. Profiling: JFR + JDK Mission Control، async-profiler (flame graph) · **Lab:** API design تمرینی (REST resource modeling) · Review

### هفته ۴ — Networking
1. TCP/IP: handshake، flow/congestion control، TIME_WAIT، Nagle ۲. HTTP/1.1، HTTP/2، HTTP/3 (QUIC)، keep-alive، connection pooling
۳. DNS: resolution، TTL، caching، failure modes ۴. TLS 1.3 handshake، certificates، mTLS ۵. Load Balancing fundamentals: L4 vs L7، algorithms، health checks
· **Lab:** طراحی ساده‌ی Load Balancer برای یک سرویس stateless · **Monthly Exam + Project Review**

**پروژه‌ی ماه:** برنامه‌ی Concurrent در Java (مثلاً crawler یا order matcher محلی) با سه نسخه: platform threads، `CompletableFuture`، virtual threads؛ مقایسه با JMH و JFR؛ گزارش performance.
**ارزیابی:** Monthly Exam (MCQ + open)، code review پروژه، تحلیل یک flame graph.

---

## ماه ۲ — Advanced Java & Spring Boot Engineering (هفته ۵–۹)
**اهداف:** کد production-quality در Java/Spring؛ فهم درونی Spring به‌جای «جادو».
- **هفته ۵ — Advanced Java:** Advanced OOP، SOLID (با مثال نقض و اصلاح)، Composition vs Inheritance، Generics (variance، wildcards، type erasure)، Collections internals (`HashMap`، `ArrayList`، `TreeMap`) · Lab: data modeling تمرینی
- **هفته ۶ — Functional & Meta:** Streams API (lazy evaluation، collectors، parallel streams pitfalls)، Functional programming در Java، records/sealed/pattern matching، Exception handling strategy، Reflection & Annotations (annotation processor) · Lab: API design برای یک سرویس پرداخت ساده
- **هفته ۷ — Spring Core:** IoC container، Dependency Injection، Bean Lifecycle و scopes، Spring AOP (proxy-based، self-invocation pitfall)، Auto Configuration (conditions، نوشتن starter) · Lab: Architecture — layered vs feature-packaging
- **هفته ۸ — Persistence & Security:** Spring Data JPA، Hibernate internals (persistence context، dirty checking، N+1، fetch strategies)، Transaction Management (propagation، isolation، `@Transactional` pitfalls)، Spring Security (filter chain، authentication، authorization، CSRF، password storage) · Lab: estimation + API برای Notification ساده
- **هفته ۹ — Testing:** Unit testing با JUnit 5 و Mockito (و کی mock نکنیم)، Integration testing، Testcontainers، test slices، contract testing intro · Monthly Exam

**پروژه:** Spring Boot application با authentication/authorization، validation، logging، تست (unit + Testcontainers)، clean code؛ code review توسط Mentor با checklist.

---

## ماه ۳ — Database Engineering (هفته ۱۰–۱۳)
- **هفته ۱۰ — Internals & Indexing:** Relational DB internals، PostgreSQL architecture (processes، shared buffers، WAL)، B-Tree، Hash index، Composite index و ترتیب ستون‌ها · Lab: data modeling برای یک فروشگاه
- **هفته ۱۱ — Query Performance:** Query execution plans، `EXPLAIN ANALYZE`، query optimization، Normalization، Denormalization (کی و چرا) · Lab: بهینه‌سازی schema تحت بار
- **هفته ۱۲ — Transactions & Concurrency:** ACID، Isolation levels و anomalies، MVCC در PostgreSQL، Locking و Deadlocks، Optimistic vs Pessimistic locking · Lab: طراحی رزرو صندلی بدون double-booking
- **هفته ۱۳ — Scaling Data:** Connection pooling (HikariCP sizing)، Replication، Partitioning، Sharding، SQL vs NoSQL، Redis internals (data structures، persistence، eviction) · **Lab: Case Study #1 — URL Shortener** · Monthly Exam

**پروژه:** طراحی و بهینه‌سازی یک application پرترافیک (دیتاست بزرگ تولیدی، load test، index tuning، گزارش قبل/بعد با `EXPLAIN ANALYZE`).

---

## ماه ۴ — Software Architecture (هفته ۱۴–۱۸) ★
در هر موضوع: **چه وقت استفاده نکنیم** بخش اجباری درس است.
- **هفته ۱۴ — Fundamentals:** Architecture fundamentals، Architectural characteristics و Quality attributes، Coupling & Cohesion (connascence)، Layered architecture، Architecture trade-offs · Lab: انتخاب characteristics برای یک سیستم واقعی
- **هفته ۱۵ — Structure:** Clean Architecture، Hexagonal، Onion (مقایسه و هزینه‌ها)، Modular Monolith، Microservices (و هزینه‌های واقعی‌شان) · Lab: Modular monolith vs Microservices برای یک startup
- **هفته ۱۶ — Strategic DDD:** Domain-Driven Design، Ubiquitous language، Bounded Context، Context Mapping، Event Storming · Lab: طراحی bounded contextها
- **هفته ۱۷ — Tactical DDD:** Aggregates (consistency boundary)، Entities، Value Objects، Domain Events، Repository pattern · Lab: refactor یک monolith
- **هفته ۱۸ — Advanced & Governance:** CQRS، Event Sourcing (و دلایل استفاده نکردن)، ADRها، Evolutionary architecture و fitness functions، Architecture testing (ArchUnit) · Monthly Exam

**پروژه:** طراحی e-commerce ماژولار با DDD و Hexagonal: Context Map، C4 diagrams، ۳ ADR، پیاده‌سازی یک bounded context با تست معماری.

---

## ماه ۵ — Distributed Systems (هفته ۱۹–۲۲)
- **هفته ۱۹ — Fundamentals:** Fallacies، Network partitions، Partial failures، CAP، PACELC، Consistency models (strong، eventual، causal، read-your-writes) · Lab: انتخاب consistency برای سبد خرید
- **هفته ۲۰ — Transactions across services:** Distributed transactions، Two-Phase Commit، Saga (choreography vs orchestration)، Outbox pattern، Idempotency · Lab: طراحی Saga سفارش
- **هفته ۲۱ — Resilience:** Retry strategies، Exponential backoff + jitter، Circuit Breaker، Bulkhead، timeouts، Service discovery · **Lab: Case Study #12 — API Rate Limiter**
- **هفته ۲۲ — Coordination:** Replication، Distributed locking (و خطرهایش)، Leader election، Consensus fundamentals، Raft، Message ordering، At-least-once / At-most-once / Exactly-once و محدودیت‌های عملی آن · Monthly Exam

**پروژه:** سیستم event-driven پردازش سفارش (Outbox، idempotent consumers، Saga، تست failure injection).

---

## ماه ۶ — Advanced System Design (هفته ۲۳–۲۷) ★★ بالاترین اولویت
هر Case Study کامل: Requirements، Capacity، API، DB schema، HLD، component design، data flow، failure scenarios،
scalability، security، trade-offs، diagram، follow-up questions. Mentor مثل interviewer عمل می‌کند و reference solution فقط بعد از تلاش باز می‌شود.
- **هفته ۲۳ — Method:** Functional/Non-functional requirements، Capacity/Traffic/Storage/Bandwidth estimation، API design، Data modeling، HLD vs LLD · Lab: **#9 Notification System**
- **هفته ۲۴ — Scaling building blocks:** Horizontal vs Vertical scaling، Load balancers، Caching strategies (cache-aside، write-through، stampede)، CDN، Database scaling (replication، sharding) · Lab: **#4 Twitter/X Timeline** (fan-out on write vs read)
- **هفته ۲۵ — Async & protection:** Message queues، Event streaming، Rate limiting، Fault tolerance، High availability · Lab: **#3 Instagram** و جلسه‌ی Core: **#2 WhatsApp**
- **هفته ۲۶ — Operations:** Disaster recovery (RPO/RTO)، Observability، Security، Cost optimization، Architectural trade-offs · Lab: **#5 YouTube**
- **هفته ۲۷ — Integration:** جلسات Core به‌صورت Case Study: **#7 Uber** (geo-indexing، matching)، **#8 Payment Processing** (idempotency، ledger، reconciliation) · Lab: Mock interview کامل · Monthly Exam + **Quarterly Senior simulation #2**

---

## ماه ۷ — Messaging, Event-Driven Systems & Microservices (هفته ۲۸–۳۱)
- **هفته ۲۸ — Kafka:** Kafka architecture، Topics & Partitions، Consumer groups، Offsets، Replication (ISR)، Delivery semantics · Lab: **#13 Real-Time Chat System**
- **هفته ۲۹ — Choosing & designing:** Kafka vs RabbitMQ، Event-Driven Architecture، Event contracts، Schema evolution (Avro/Protobuf، compatibility) · Lab: **#10 E-commerce Platform**
- **هفته ۳۰ — Service communication:** REST، gRPC، API Gateway، Service Mesh (کی لازم است)، Distributed tracing · Lab: Architecture — طراحی event-driven
- **هفته ۳۱ — Consistency in practice:** Saga و Outbox با Kafka، debezium/CDC concept، idempotent consumers، DLQ · Monthly Exam

**پروژه:** Distributed order management با Spring Boot، PostgreSQL، Kafka، Redis.

---

## ماه ۸ — Cloud, DevOps & Infrastructure (هفته ۳۲–۳۵)
- **هفته ۳۲ — Linux & Containers:** Linux essentials برای مهندس backend، Docker، Container internals (namespaces، cgroups، layers) · Lab: **#11 Distributed Job Scheduler**
- **هفته ۳۳ — Kubernetes:** Pods، Deployments، Services، Ingress، ConfigMaps، Secrets، probes، resources · Lab: deployment architecture
- **هفته ۳۴ — Delivery:** Helm، CI/CD، GitHub Actions، Deployment strategies (Rolling، Blue-Green، Canary)، Autoscaling (HPA) · Lab: طراحی pipeline
- **هفته ۳۵ — Cloud & IaC:** Cloud fundamentals، AWS architecture (VPC، compute، storage، managed DB)، Networking، Infrastructure as Code، Terraform · Monthly Exam

**پروژه:** deploy سیستم ماه ۷ با Docker و Kubernetes (محلی با kind/k3d؛ cloud اختیاری و با هزینه‌ی اعلام‌شده).

---

## ماه ۹ — Reliability, Performance & Security (هفته ۳۶–۳۹)
- **هفته ۳۶ — Performance:** Performance engineering، Profiling، Load / Stress testing (k6 یا Gatling)، Benchmarking، JVM tuning، Memory leaks · Lab: **#6 Netflix** (CDN، encoding pipeline، resiliency)
- **هفته ۳۷ — Observability:** Metrics، Logs، Distributed tracing، OpenTelemetry، Prometheus، Grafana · Lab: طراحی observability
- **هفته ۳۸ — Reliability practice:** SLI، SLO، SLA، Error budgets، Incident management، Postmortems (blameless) · Lab: incident simulation
- **هفته ۳۹ — Security:** OWASP Top 10، OAuth 2.0، OpenID Connect، JWT (و اشتباهات رایج)، Encryption (at rest / in transit)، Secrets management · Monthly Exam + **Quarterly simulation #3**

**پروژه:** performance testing و reliability improvements روی سیستم توزیع‌شده (SLO تعریف‌شده، گزارش قبل/بعد).

---

## ماه ۱۰ — Advanced System Design & Architecture Mastery (هفته ۴۰–۴۳)
- **هفته ۴۰ — Global scale:** Multi-region architecture، Global distributed systems، Data consistency across regions، HA & DR · Lab: **#14 Search Engine**
- **هفته ۴۱ — SaaS & data:** Multi-tenant systems (isolation models)، Large-scale data processing، Stream processing، Backpressure · Lab: **#15 Cloud File Storage**
- **هفته ۴۲ — Specialized architectures:** Distributed caching، Search architecture، Real-time systems، Cost-aware architecture · Lab: Mock interview سطح Senior+
- **هفته ۴۳ — Evolution:** Architecture evolution، Technical debt management، migration strategies (strangler fig) · Monthly Exam

**پروژه:** طراحی SaaS چندمستأجری بزرگ (سند معماری، C4، ADRها، cost model).

---

## ماه ۱۱ — Senior Engineer & Tech Lead Skills (هفته ۴۴–۴۷)
- **هفته ۴۴ — Decisions:** Technical decision making، Architecture reviews، ADR writing، RFC writing · Lab: architecture review simulation
- **هفته ۴۵ — People & quality:** Code reviews، Mentoring، Engineering standards، Technical documentation، Engineering communication · Lab: code review واقعی روی PR
- **هفته ۴۶ — Delivery leadership:** Project estimation، Risk management، Technical debt prioritization، Cross-team collaboration، Stakeholder communication · Lab: estimation + risk register
- **هفته ۴۷ — Leading under pressure:** Conflict resolution، Incident leadership، Team technical strategy، Engineering culture · Monthly Exam + **Tech Lead interview simulation**

**پروژه:** Technical proposal کامل برای redesign یک سیستم بزرگ و دفاع از تصمیم‌ها در جلسه‌ی شبیه‌سازی‌شده با Mentor.

---

## ماه ۱۲ — Capstone & Final Evaluation (هفته ۴۸–۵۲)
Capstone: سیستم production-grade با Java، Spring Boot، PostgreSQL، Redis، Kafka، Docker، Kubernetes،
Observability، Security، Distributed architecture، Automated testing، CI/CD.
- **هفته ۴۸:** Requirements document، Architecture document، C4 diagrams، Database design
- **هفته ۴۹:** پیاده‌سازی هسته + API documentation + ADRها
- **هفته ۵۰:** Deployment architecture، Monitoring، Performance report
- **هفته ۵۱:** Security review، Failure analysis (chaos experiments)، Technical presentation
- **هفته ۵۲:** **Final Evaluation:** System Design interview، Architecture review، Java/Spring deep-dive، Leadership interview، گزارش نهایی آمادگی (Senior / Tech Lead) فقط بر اساس شواهد.

---

## ارزیابی‌ها در طول سال
| نوع | زمان |
|---|---|
| Daily quiz + active recall | هر Core Session |
| Weekly assessment | روز ۷ هر هفته |
| Monthly exam + project review + گزارش ماهانه | آخر هر ماه |
| Quarterly simulation (Senior / SD interview / architecture review) | هفته‌های ۱۳، ۲۷، ۳۹، ۵۲ |

## Case Studyهای System Design (پوشش هر ۱۵ مورد)
| # | Case Study | زمان |
|---|---|---|
| 1 | URL Shortener | هفته ۱۳ |
| 12 | API Rate Limiter | هفته ۲۱ |
| 9 | Notification System | هفته ۲۳ |
| 4 | Twitter/X Timeline | هفته ۲۴ |
| 2 | WhatsApp | هفته ۲۵ |
| 3 | Instagram | هفته ۲۵ |
| 5 | YouTube | هفته ۲۶ |
| 7 | Uber | هفته ۲۷ |
| 8 | Payment Processing | هفته ۲۷ |
| 13 | Real-Time Chat System | هفته ۲۸ |
| 10 | E-commerce Platform | هفته ۲۹ |
| 11 | Distributed Job Scheduler | هفته ۳۲ |
| 6 | Netflix | هفته ۳۶ |
| 14 | Search Engine | هفته ۴۰ |
| 15 | Cloud File Storage | هفته ۴۱ |
