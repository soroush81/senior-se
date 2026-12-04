# نقشه‌ی راه ۱۲ ماهه — Engineering Growth Academy (System Design محور)

> نسخه‌ی ۲۰۲۶-۱۲-۰۴، تصمیم مالک: تمرکز روی **System Design**، بدون درس کدنویسی (Java/JVM حذف شد).
> منبع حقیقت `curriculum/syllabus/*.yaml` است؛ این فایل خلاصه‌ی آن است.

## ساختار
- ۵۲ هفته × ۷ روز × ۶۰ دقیقه. روز ۱ تا ۵: درس (Review ۵ / Lesson ۲۰ / Practice طراحی روی کاغذ ۱۵ / Exercise ۱۰ / Quiz ۵ / Journal ۵).
- روز ۶: **Design Lab** (یک طراحی کامل روی کاغذ). روز ۷: مرور هفته؛ هفته‌ی آخر هر ماه: آزمون ماهانه.
- در درس‌ها کد نیست: بخش ۶ هر درس یک مثال طراحی (نمودار، عدد، trade-off) است.

| ماه | عنوان | هفته‌ها | هدف سطح | پروژه |
|---|---|---|---|---|
| 1 | مبانی System Design (System Design Foundations) | 1–4 | SD ≥ 2.5، CS ≥ 2.5 | سند طراحی (design doc) یک URL shortener: requirements، تخمین، API، داده، scaling |
| 2 | داده و پایگاه‌داده (Data and Databases) | 5–9 | DB ≥ 3، SD ≥ 3 | سند طراحی لایه‌ی داده‌ی یک فروشگاه اینترنتی: schema، index، replication، sharding |
| 3 | Caching، Messaging و سیستم‌های Async (Caching, Messaging and Async Systems) | 10–13 | SD ≥ 3، DIST ≥ 3 | سند طراحی یک notification system چندکاناله با queue، retry و rate limit |
| 4 | مبانی سیستم‌های توزیع‌شده (Distributed Systems Fundamentals) | 14–18 | DIST ≥ 3.5، SD ≥ 3 | سند طراحی checkout یک فروشگاه با saga، outbox و resilience |
| 5 | معماری نرم‌افزار (Software Architecture) | 19–22 | ARCH ≥ 3.5، SD ≥ 3.5 | سند معماری و چند ADR برای شکستن یک monolith (strangler fig) |
| 6 | Reliability، Performance و عملیات (Reliability, Performance and Operations) | 23–27 | PERF ≥ 3.5، SD ≥ 3.5، INFRA ≥ 3 | طرح reliability یک سرویس: SLO، alert، DR، capacity plan و runbook |
| 7 | امنیت و Case Studyهای کلاسیک (Security and Classic Case Studies) | 28–31 | SD ≥ 4، SEC ≥ 3 | سند طراحی کامل یک ride-hailing app |
| 8 | Case Studyهای پیشرفته (Advanced Case Studies) | 32–35 | SD ≥ 4، DIST ≥ 4 | سند طراحی یک distributed key-value store |
| 9 | مقیاس جهانی و سیستم‌های داده‌محور (Global Scale and Data-Intensive Systems) | 36–39 | SD ≥ 4.5، DIST ≥ 4 | سند طراحی active-active multi-region برای یک سرویس پیام‌رسان |
| 10 | Tech Lead: رهبری تصمیم‌های فنی (Tech Lead: Leading Technical Decisions) | 40–43 | LEAD ≥ 3.5، ARCH ≥ 4 | یک RFC کامل برای یک تغییر معماری، با بخش ریسک و rollout |
| 11 | پروژه‌ی طراحی نهایی (Capstone Design) | 44–47 | SD ≥ 4.5، ARCH ≥ 4، LEAD ≥ 3.5 | Capstone: سند طراحی کامل یک سیستم بزرگ به انتخاب خودت، با RFC، ADRها و برنامه‌ی rollout |
| 12 | آمادگی مصاحبه و ارزیابی نهایی (Interview Readiness and Final Evaluation) | 48–52 | SD ≥ 4.5، LEAD ≥ 4 | پرونده‌ی شواهد: design docها، ADRها، RFC و mock interviewها |

## ماه 1: مبانی System Design

**هفته‌ی 1: Thinking in Systems**

1. (CORE) What system design is: components, trade-offs and a repeatable process
2. (CORE) Requirements: functional vs non-functional, constraints and clarifying questions
3. (CORE) Latency and throughput: percentiles, p99 and tail latency
4. (CORE) Availability in numbers: nines, SLIs, SLOs and error budgets
5. (CORE) Back-of-the-envelope estimation: QPS, storage and bandwidth
6. (LAB) Lab: requirements and estimates for a photo-sharing app
7. (REVIEW) مرور هفته ۱ و Weekly Assessment

**هفته‌ی 2: Networking for System Designers**

1. (CORE) The life of a web request: DNS, TCP, TLS, HTTP, servers
2. (CORE) TCP and UDP for designers: connections, handshake cost, head-of-line blocking
3. (CORE) HTTP/1.1, HTTP/2, HTTP/3: keep-alive and connection reuse
4. (CORE) DNS: resolution, TTL, DNS-based load balancing and failover
5. (CORE) TLS and HTTPS: handshake cost and where TLS terminates
6. (LAB) Lab: latency budget of one request, end to end
7. (REVIEW) مرور هفته ۲ و Weekly Assessment

**هفته‌ی 3: APIs**

1. (CORE) API styles: REST, RPC/gRPC, GraphQL and when to use each
2. (CORE) REST resource modeling, status codes and versioning
3. (CORE) Pagination, filtering and idempotency keys
4. (CORE) Real-time APIs: polling, long polling, SSE, WebSockets
5. (CORE) API gateway, BFF and authentication at the edge
6. (LAB) Lab: the API of a URL shortener
7. (REVIEW) مرور هفته ۳ و Weekly Assessment

**هفته‌ی 4: Scaling Basics**

1. (CORE) Vertical vs horizontal scaling and stateless services
2. (CORE) Load balancing: L4 vs L7, algorithms, health checks
3. (CORE) Caching: where to cache and what a hit ratio buys you
4. (CORE) CDNs and static content
5. (CORE) Case study: URL shortener, end to end
6. (LAB) Lab: scale the URL shortener 100x
7. (EXAM) Monthly exam + design doc review (ماه ۱)


## ماه 2: داده و پایگاه‌داده

**هفته‌ی 5: Relational Data Modeling**

1. (CORE) Data modeling from access patterns
2. (CORE) Normalization and deliberate denormalization
3. (CORE) Indexes: B-tree, composite and covering indexes
4. (CORE) Reading query plans: why a query is slow
5. (CORE) Storage engines: B-trees vs LSM-trees and the write-ahead log
6. (LAB) Lab: schema and indexes for a product catalog
7. (REVIEW) مرور هفته ۵ و Weekly Assessment

**هفته‌ی 6: Transactions**

1. (CORE) ACID: what each letter really promises
2. (CORE) Isolation levels and anomalies
3. (CORE) MVCC: how readers and writers avoid blocking
4. (CORE) Locking: optimistic vs pessimistic, deadlocks
5. (CORE) The database as a bottleneck: connections and pooling
6. (LAB) Lab: prevent double booking in a ticketing system
7. (REVIEW) مرور هفته ۶ و Weekly Assessment

**هفته‌ی 7: Scaling Databases**

1. (CORE) Replication: leader-follower, synchronous vs asynchronous
2. (CORE) Read replicas and replication lag
3. (CORE) Partitioning and sharding strategies
4. (CORE) Consistent hashing
5. (CORE) Hot keys, hot partitions and resharding
6. (LAB) Lab: shard a users and posts dataset
7. (REVIEW) مرور هفته ۷ و Weekly Assessment

**هفته‌ی 8: Beyond Relational**

1. (CORE) SQL vs NoSQL: choosing by workload, not by fashion
2. (CORE) Key-value and document stores
3. (CORE) Wide-column stores
4. (CORE) Redis: data structures, persistence and eviction
5. (CORE) Time-series, graph and search engines as databases
6. (LAB) Lab: pick the storage for four different workloads
7. (REVIEW) مرور هفته ۸ و Weekly Assessment

**هفته‌ی 9: Files, Search and Analytics**

1. (CORE) Object storage for files, images and video
2. (CORE) Search: inverted indexes and a search architecture
3. (CORE) OLTP vs OLAP: warehouses and lakes
4. (CORE) Case study: cloud file storage
5. (CORE) Case study: the Instagram data layer
6. (LAB) Lab: storage design for a photo-sharing app
7. (EXAM) Monthly exam + design doc review (ماه ۲)


## ماه 3: Caching، Messaging و سیستم‌های Async

**هفته‌ی 10: Caching in Depth**

1. (CORE) Cache patterns: cache-aside, read-through, write-through, write-behind
2. (CORE) Invalidation, TTLs and stale data
3. (CORE) Cache stampedes and the thundering herd
4. (CORE) Distributed caches: Redis eviction and clustering
5. (CORE) Multi-level caching and HTTP cache control at the CDN
6. (LAB) Lab: caching for a product page under heavy read load
7. (REVIEW) مرور هفته ۱۰ و Weekly Assessment

**هفته‌ی 11: Queues**

1. (CORE) Why async: decoupling, smoothing load, retries
2. (CORE) Queues vs publish/subscribe
3. (CORE) Delivery semantics: at-most-once, at-least-once, exactly-once
4. (CORE) Idempotent consumers and deduplication
5. (CORE) Backpressure, poison messages and dead-letter queues
6. (LAB) Lab: async order processing with failures
7. (REVIEW) مرور هفته ۱۱ و Weekly Assessment

**هفته‌ی 12: Event Streaming**

1. (CORE) Kafka architecture: brokers, topics, replication
2. (CORE) Partitions, ordering and consumer groups
3. (CORE) Kafka vs RabbitMQ: log vs broker
4. (CORE) Event contracts and schema evolution
5. (CORE) Stream processing: windows, state and late events
6. (LAB) Lab: an activity-feed event pipeline
7. (REVIEW) مرور هفته ۱۲ و Weekly Assessment

**هفته‌ی 13: Rate Limiting and Scheduling**

1. (CORE) Rate-limiting algorithms: token bucket, leaky bucket, windows
2. (CORE) Case study: distributed rate limiter
3. (CORE) Case study: distributed job scheduler
4. (CORE) Case study: notification system
5. (CORE) Case study: news feed (fan-out on write vs read)
6. (LAB) Lab: design review of your notification system
7. (EXAM) Monthly exam + design doc review (ماه ۳)


## ماه 4: مبانی سیستم‌های توزیع‌شده

**هفته‌ی 14: Failure, Time and Consistency**

1. (CORE) Fallacies of distributed computing and partial failure
2. (CORE) Time, clocks and ordering
3. (CORE) CAP and PACELC
4. (CORE) Consistency models: from linearizable to eventual
5. (CORE) Conflicts: last-write-wins, version vectors, CRDTs
6. (LAB) Lab: pick a consistency model for five features
7. (REVIEW) مرور هفته ۱۴ و Weekly Assessment

**هفته‌ی 15: Replication and Consensus**

1. (CORE) Replication strategies: single-leader, multi-leader, leaderless
2. (CORE) Quorums and leaderless replication
3. (CORE) Leader election, leases and fencing tokens
4. (CORE) Consensus with Raft
5. (CORE) Coordination services: ZooKeeper and etcd
6. (LAB) Lab: what happens during a network partition
7. (REVIEW) مرور هفته ۱۵ و Weekly Assessment

**هفته‌ی 16: Distributed Transactions**

1. (CORE) Two-phase commit and its limits
2. (CORE) Sagas: choreography vs orchestration
3. (CORE) Transactional outbox
4. (CORE) Change data capture
5. (CORE) Distributed locks and why they are dangerous
6. (LAB) Lab: checkout across order, payment and stock services
7. (REVIEW) مرور هفته ۱۶ و Weekly Assessment

**هفته‌ی 17: Resilience**

1. (CORE) Timeouts, retries, backoff and jitter
2. (CORE) Circuit breakers and bulkheads
3. (CORE) Load shedding and graceful degradation
4. (CORE) Service discovery
5. (CORE) Health checks and failure detection
6. (LAB) Lab: make a slow dependency survivable
7. (REVIEW) مرور هفته ۱۷ و Weekly Assessment

**هفته‌ی 18: Case Studies: Messaging and Money**

1. (CORE) Case study: real-time chat
2. (CORE) Case study: WhatsApp-scale messaging
3. (CORE) Case study: online presence
4. (CORE) Case study: payment processing
5. (CORE) Case study: ledger and double-entry bookkeeping
6. (LAB) Lab: design a chat system end to end
7. (EXAM) Monthly exam + design doc review (ماه ۴)


## ماه 5: معماری نرم‌افزار

**هفته‌ی 19: Architecture Thinking**

1. (CORE) Architecture characteristics (quality attributes)
2. (CORE) Trade-off analysis
3. (CORE) Coupling and cohesion
4. (CORE) Layered, clean and hexagonal architecture
5. (CORE) Architecture decision records
6. (LAB) Lab: write an ADR for a real decision
7. (REVIEW) مرور هفته ۱۹ و Weekly Assessment

**هفته‌ی 20: Monoliths and Services**

1. (CORE) The modular monolith
2. (CORE) Microservices and their real costs
3. (CORE) Finding service boundaries
4. (CORE) Sync vs async communication between services
5. (CORE) Data ownership between services
6. (LAB) Lab: split a monolith on paper
7. (REVIEW) مرور هفته ۲۰ و Weekly Assessment

**هفته‌ی 21: Domain-Driven Design**

1. (CORE) Strategic DDD: bounded contexts and context maps
2. (CORE) Event storming
3. (CORE) Tactical DDD: aggregates and domain events
4. (CORE) Event-driven architecture
5. (CORE) CQRS
6. (LAB) Lab: event storming a food-delivery domain
7. (REVIEW) مرور هفته ۲۱ و Weekly Assessment

**هفته‌ی 22: Evolving Architecture**

1. (CORE) Event sourcing and when not to use it
2. (CORE) Migrations and the strangler fig
3. (CORE) Evolutionary architecture and fitness functions
4. (CORE) Multi-tenant SaaS isolation models
5. (CORE) Writing a system design document
6. (LAB) Lab: architecture review of last month's design
7. (EXAM) Monthly exam + design doc review (ماه ۵)


## ماه 6: Reliability، Performance و عملیات

**هفته‌ی 23: Observability**

1. (CORE) Metrics, logs and traces
2. (CORE) Distributed tracing
3. (CORE) Designing SLOs
4. (CORE) Alerting on symptoms, not causes
5. (CORE) Capacity signals and dashboards
6. (LAB) Lab: SLOs and alerts for a checkout service
7. (REVIEW) مرور هفته ۲۳ و Weekly Assessment

**هفته‌ی 24: High Availability and Disaster Recovery**

1. (CORE) Fault tolerance and high availability
2. (CORE) Redundancy and failover patterns
3. (CORE) Disaster recovery: RPO and RTO
4. (CORE) Multi-region: active-passive vs active-active
5. (CORE) Backups and restore testing
6. (LAB) Lab: DR plan for a payments database
7. (REVIEW) مرور هفته ۲۴ و Weekly Assessment

**هفته‌ی 25: Performance and Capacity**

1. (CORE) A performance method: USE and RED
2. (CORE) Load and stress testing
3. (CORE) Queueing basics and Little's law
4. (CORE) Capacity planning
5. (CORE) Reducing latency: where the time goes
6. (LAB) Lab: capacity plan for a sale event
7. (REVIEW) مرور هفته ۲۵ و Weekly Assessment

**هفته‌ی 26: Infrastructure for Designers**

1. (CORE) Containers: what they isolate and what they don't
2. (CORE) Kubernetes core objects for system designers
3. (CORE) Deployment strategies: rolling, blue-green, canary
4. (CORE) Autoscaling
5. (CORE) Cloud building blocks
6. (LAB) Lab: deployment and scaling plan for a stateless API
7. (REVIEW) مرور هفته ۲۶ و Weekly Assessment

**هفته‌ی 27: Incidents and Cost**

1. (CORE) Incident management
2. (CORE) Blameless postmortems
3. (CORE) Chaos engineering
4. (CORE) Cost-aware architecture
5. (CORE) Infrastructure as code
6. (LAB) Lab: write a postmortem for a realistic outage
7. (EXAM) Monthly exam + design doc review (ماه ۶)


## ماه 7: امنیت و Case Studyهای کلاسیک

**هفته‌ی 28: Security by Design**

1. (CORE) Threat modeling
2. (CORE) OAuth 2.0 and OpenID Connect
3. (CORE) Sessions vs tokens, JWT pitfalls
4. (CORE) Encryption in transit and at rest
5. (CORE) Secrets management
6. (LAB) Lab: threat model of a file-sharing service
7. (REVIEW) مرور هفته ۲۸ و Weekly Assessment

**هفته‌ی 29: Feeds and Search**

1. (CORE) Case study: Twitter/X timeline
2. (CORE) Case study: Instagram
3. (CORE) Case study: search autocomplete
4. (CORE) Case study: web crawler
5. (CORE) Case study: search engine
6. (LAB) Lab: design a news feed in 45 minutes
7. (REVIEW) مرور هفته ۲۹ و Weekly Assessment

**هفته‌ی 30: Video**

1. (CORE) Case study: YouTube
2. (CORE) Case study: video upload and transcoding
3. (CORE) Case study: Netflix
4. (CORE) CDNs at scale
5. (CORE) Case study: live streaming
6. (LAB) Lab: design a video platform in 45 minutes
7. (REVIEW) مرور هفته ۳۰ و Weekly Assessment

**هفته‌ی 31: Location and Commerce**

1. (CORE) Geospatial indexing: geohash and quadtrees
2. (CORE) Case study: Uber
3. (CORE) Case study: e-commerce platform
4. (CORE) Case study: flash sale and inventory
5. (CORE) Case study: hotel and ticket booking
6. (LAB) Lab: design a ride-hailing app in 45 minutes
7. (EXAM) Monthly exam + design doc review (ماه ۷)


## ماه 8: Case Studyهای پیشرفته

**هفته‌ی 32: Collaboration and Monitoring**

1. (CORE) Case study: cloud file sync and conflicts
2. (CORE) Case study: collaborative editing
3. (CORE) Case study: metrics and monitoring system
4. (CORE) Case study: real-time leaderboard
5. (CORE) Case study: unique ID generator
6. (LAB) Lab: design a monitoring system in 45 minutes
7. (REVIEW) مرور هفته ۳۲ و Weekly Assessment

**هفته‌ی 33: Building the Building Blocks**

1. (CORE) Case study: distributed key-value store
2. (CORE) Case study: distributed cache
3. (CORE) Case study: distributed message queue
4. (CORE) Case study: distributed job scheduler, revisited
5. (CORE) Case study: rate limiter at global scale
6. (LAB) Lab: design a key-value store in 45 minutes
7. (REVIEW) مرور هفته ۳۳ و Weekly Assessment

**هفته‌ی 34: Money and Data**

1. (CORE) Case study: payment system, deep dive
2. (CORE) Case study: digital wallet and ledger
3. (CORE) Case study: ad click aggregation
4. (CORE) Batch vs stream processing
5. (CORE) Data pipelines: ETL and ELT
6. (LAB) Lab: design ad click aggregation in 45 minutes
7. (REVIEW) مرور هفته ۳۴ و Weekly Assessment

**هفته‌ی 35: The System Design Interview**

1. (CORE) The interview method: structure and time management
2. (CORE) Mock interview: chat system
3. (CORE) Mock interview: news feed
4. (CORE) Mock interview: file storage
5. (CORE) Mock interview: payment system
6. (LAB) Lab: self-review of your four mock interviews
7. (EXAM) Monthly exam + design doc review (ماه ۸)


## ماه 9: مقیاس جهانی و سیستم‌های داده‌محور

**هفته‌ی 36: Going Global**

1. (CORE) Multi-region active-active
2. (CORE) Geo-routing, anycast and global load balancing
3. (CORE) Data residency and compliance constraints
4. (CORE) Edge computing and CDNs as compute
5. (CORE) Cost at global scale
6. (LAB) Lab: take a single-region service global
7. (REVIEW) مرور هفته ۳۶ و Weekly Assessment

**هفته‌ی 37: Data-Intensive Systems**

1. (CORE) Lambda and Kappa architectures
2. (CORE) Warehouses, lakes and lakehouses
3. (CORE) Change data capture at scale
4. (CORE) Case study: recommendation system
5. (CORE) Case study: real-time fraud detection
6. (LAB) Lab: design a real-time analytics pipeline
7. (REVIEW) مرور هفته ۳۷ و Weekly Assessment

**هفته‌ی 38: Hard Problems**

1. (CORE) Case study: live streaming at scale, revisited
2. (CORE) Case study: global chat with presence
3. (CORE) Case study: Uber dispatch at peak
4. (CORE) Case study: search engine ranking and freshness
5. (CORE) Case study: Netflix-style resilience
6. (LAB) Lab: mock interview with a hard follow-up
7. (REVIEW) مرور هفته ۳۸ و Weekly Assessment

**هفته‌ی 39: Synthesis**

1. (CORE) Patterns that repeat across systems
2. (CORE) Common design mistakes and how to spot them
3. (CORE) Mock interview: global e-commerce
4. (CORE) Mock interview: video platform
5. (CORE) Mock interview: booking system
6. (LAB) Lab: review of your design doc from month 8
7. (EXAM) Monthly exam + design doc review (ماه ۹)


## ماه 10: Tech Lead: رهبری تصمیم‌های فنی

**هفته‌ی 40: Technical Decisions**

1. (CORE) Technical decision making
2. (CORE) Writing RFCs and design docs
3. (CORE) Running architecture reviews
4. (CORE) Engineering standards and documentation
5. (CORE) Build vs buy
6. (LAB) Lab: write an RFC
7. (REVIEW) مرور هفته ۴۰ و Weekly Assessment

**هفته‌ی 41: Risk, Debt and Migration**

1. (CORE) Project estimation and risk
2. (CORE) Prioritizing technical debt
3. (CORE) Planning a large migration
4. (CORE) Rollouts: feature flags, canaries and rollback plans
5. (CORE) Cost reviews
6. (LAB) Lab: migration plan with risks and milestones
7. (REVIEW) مرور هفته ۴۱ و Weekly Assessment

**هفته‌ی 42: People and Communication**

1. (CORE) Communicating with engineers and stakeholders
2. (CORE) Cross-team collaboration
3. (CORE) Resolving technical conflict
4. (CORE) Mentoring
5. (CORE) Design review as teaching
6. (LAB) Lab: present a design to a skeptical audience
7. (REVIEW) مرور هفته ۴۲ و Weekly Assessment

**هفته‌ی 43: Running Systems as a Lead**

1. (CORE) Incident leadership
2. (CORE) Postmortem culture
3. (CORE) Team technical strategy
4. (CORE) Engineering culture
5. (CORE) Reliability as a team practice
6. (LAB) Lab: run a simulated incident
7. (EXAM) Monthly exam + design doc review (ماه ۱۰)


## ماه 11: پروژه‌ی طراحی نهایی

**هفته‌ی 44: Capstone: Scope and Requirements**

1. (CORE) Choosing the capstone system and its scope
2. (CORE) Requirements and SLOs
3. (CORE) Estimation and capacity
4. (CORE) API design
5. (CORE) Data model and storage choices
6. (LAB) Lab: peer-style review of scope and requirements
7. (REVIEW) مرور هفته ۴۴ و Weekly Assessment

**هفته‌ی 45: Capstone: High-Level Design**

1. (CORE) High-level architecture
2. (CORE) Service boundaries and communication
3. (CORE) Caching and async flows
4. (CORE) Consistency and transactions
5. (CORE) ADRs for the key decisions
6. (LAB) Lab: architecture review of the high-level design
7. (REVIEW) مرور هفته ۴۵ و Weekly Assessment

**هفته‌ی 46: Capstone: Scale and Reliability**

1. (CORE) Scaling the bottlenecks
2. (CORE) Failure modes and resilience
3. (CORE) Observability plan
4. (CORE) Disaster recovery and multi-region
5. (CORE) Security and threat model
6. (LAB) Lab: failure-injection walkthrough on paper
7. (REVIEW) مرور هفته ۴۶ و Weekly Assessment

**هفته‌ی 47: Capstone: Cost, Rollout and Defense**

1. (CORE) Cost model
2. (CORE) Rollout and migration plan
3. (CORE) Writing the final design document
4. (CORE) Preparing the defense
5. (PROJECT) Capstone defense
6. (LAB) Lab: defense rehearsal with hard questions
7. (EXAM) Monthly exam + design doc review (ماه ۱۱)


## ماه 12: آمادگی مصاحبه و ارزیابی نهایی

**هفته‌ی 48: Mock Interviews I**

1. (CORE) Mock interview: URL shortener at global scale
2. (CORE) Mock interview: notification system
3. (CORE) Mock interview: rate limiter
4. (CORE) Mock interview: distributed cache
5. (CORE) Mock interview: job scheduler
6. (LAB) Lab: review your weakest interview
7. (REVIEW) مرور هفته ۴۸ و Weekly Assessment

**هفته‌ی 49: Mock Interviews II**

1. (CORE) Mock interview: Instagram
2. (CORE) Mock interview: Uber
3. (CORE) Mock interview: collaborative editing
4. (CORE) Mock interview: metrics system
5. (CORE) Mock interview: ad click aggregation
6. (LAB) Lab: review your weakest interview
7. (REVIEW) مرور هفته ۴۹ و Weekly Assessment

**هفته‌ی 50: Leadership Scenarios**

1. (CORE) Scenario: a design you disagree with
2. (CORE) Scenario: a major incident in production
3. (CORE) Scenario: a deadline that doesn't fit the design
4. (CORE) Scenario: debt vs features
5. (CORE) Scenario: setting technical direction for a team
6. (LAB) Lab: presentation rehearsal with questions
7. (REVIEW) مرور هفته ۵۰ و Weekly Assessment

**هفته‌ی 51: Gaps**

1. (CORE) Gap review: your weakest system design areas
2. (CORE) Gap review: distributed systems
3. (CORE) Gap review: data
4. (CORE) Gap review: reliability
5. (CORE) Gap review: leadership
6. (LAB) Lab: final mock interview
7. (EXAM) Monthly exam + design doc review (ماه ۱۲)

**هفته‌ی 52: Final Evaluation**

1. (EXAM) Final: system design interview
2. (EXAM) Final: second system design interview
3. (EXAM) Final: architecture review
4. (EXAM) Final: leadership interview
5. (EXAM) Final: capstone defense
6. (EXAM) Final: evidence review
7. (EXAM) گزارش نهایی آمادگی (Senior / Tech Lead) بر اساس شواهد

