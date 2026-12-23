-- ===== 测试数据 =====
-- 注意：password_hash 使用 BCrypt 编码的 "password123"
-- 由于 shell 对 $ 符号的解释问题，此处使用 PostgreSQL 内置的 crypt 函数替代
-- 如需真实 BCrypt hash，请在应用启动后通过 API 注册或重置密码

-- ========== 用户 ==========
-- 使用 crypt() 函数生成密码 hash（需要 pgcrypto 扩展）
CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO users (username, email, password_hash, role, email_verified, user_type) VALUES
('testuser', 'testuser@example.com', crypt('password123', gen_salt('bf')), 'USER', true, 'PERSONAL'),
('demo', 'demo@example.com', crypt('password123', gen_salt('bf')), 'USER', true, 'PERSONAL'),
('admin', 'admin@example.com', crypt('password123', gen_salt('bf')), 'ADMIN', true, 'PERSONAL'),
('zhangsan', 'zhangsan@example.com', crypt('password123', gen_salt('bf')), 'USER', false, 'PERSONAL')
ON CONFLICT (username) DO NOTHING;

-- ========== 简历 ==========
INSERT INTO resumes (user_id, filename, file_path, mime_type, raw_text, parsed_json, parse_status, is_default) VALUES
(1, 'zhangsan-Java-dev.pdf', './uploads/testuser/resume1.pdf', 'application/pdf',
 'zhangsan, 5 years Java dev, Spring Boot, MyBatis, Redis, MySQL. E-commerce system architecture.',
 '{"name":"zhangsan","phone":"13800001111","email":"zhangsan@example.com","summary":"5 years Java dev","skills":["Java","Spring Boot","MyBatis","Redis","MySQL","Docker"],"experience":[{"company":"E-commerce Co","role":"Senior Java Dev","duration":"2021-2024","description":"Order system architecture"},{"company":"FinTech Co","role":"Java Dev","duration":"2019-2021","description":"Payment system"}],"education":[{"school":"Some Univ","degree":"Bachelor","major":"CS","year":"2019"}]}',
 'DONE', true),
(1, 'zhangsan-architect.pdf', './uploads/testuser/resume2.pdf', 'application/pdf',
 'zhangsan, 5 years Java dev, microservice architecture and distributed systems.',
 '{"name":"zhangsan","phone":"13800001111","email":"zhangsan@example.com","summary":"5 years Java, focus on architecture","skills":["Java","Spring Cloud","Kubernetes","Microservice","Distributed","Kafka"],"experience":[{"company":"E-commerce Co","role":"Architect","duration":"2023-2024","description":"Microservice split"}],"education":[{"school":"Some Univ","degree":"Bachelor","major":"CS","year":"2019"}]}',
 'DONE', false),
(2, 'lisi-frontend.docx', './uploads/demo/resume1.docx', 'application/docx',
 'lisi, 3 years frontend dev, Vue, React, TypeScript.',
 '{"name":"lisi","phone":"13800002222","email":"lisi@example.com","summary":"3 years frontend dev","skills":["Vue","React","TypeScript","CSS","Webpack","Node.js"],"experience":[{"company":"Internet Co","role":"Frontend Dev","duration":"2021-2024","description":"Admin panel frontend"}],"education":[{"school":"Some Univ","degree":"Bachelor","major":"SE","year":"2021"}]}',
 'DONE', true),
(3, 'admin-resume.pdf', './uploads/admin/resume1.pdf', 'application/pdf',
 'Admin test resume.',
 '{"name":"admin","phone":"13800003333","email":"admin@example.com","summary":"System admin","skills":["DevOps","Linux","Docker"],"experience":[],"education":[]}',
 'DONE', true),
(4, 'wangwu-data-eng.pdf', './uploads/zhangsan/resume1.pdf', 'application/pdf',
 'wangwu, data engineer, Spark, Flink, Kafka.',
 '{"name":"wangwu","phone":"13800004444","email":"wangwu@example.com","summary":"Data engineer","skills":["Spark","Flink","Kafka","Hive","Python","SQL"],"experience":[{"company":"BigData Co","role":"Data Engineer","duration":"2022-2024","description":"Data pipeline"}],"education":[{"school":"Some Univ","degree":"Master","major":"Data Science","year":"2022"}]}',
 'DONE', true)
ON CONFLICT DO NOTHING;

-- ========== 目标职位 ==========
INSERT INTO job_targets (resume_id, user_id, title, company, jd_text) VALUES
(1, 1, 'Senior Java Developer', 'ByteDance',
 'Requirements: 1. 5+ years Java dev, Spring Boot, MyBatis; 2. Redis, MySQL, high concurrency; 3. Microservice, Spring Cloud or Dubbo; 4. Docker, Kubernetes; 5. E-commerce or payment experience preferred.'),
(1, 1, 'Java Architect', 'Alibaba',
 'Requirements: 1. 8+ years Java, 3+ years architecture; 2. Microservice, Spring Cloud; 3. Distributed systems, CAP, consistency; 4. Kubernetes production; 5. Kafka/RocketMQ; 6. Team management.'),
(2, 1, 'Senior Architect', 'Tencent',
 'Requirements: 1. 10+ years Java; 2. Million DAU system architecture; 3. Distributed transactions, cache, MQ; 4. Cloud native; 5. Open source contributions preferred.'),
(3, 2, 'Senior Frontend Developer', 'Meituan',
 'Requirements: 1. 3+ years frontend; 2. Vue or React, large project; 3. TypeScript; 4. Webpack/Vite; 5. Node.js preferred; 6. Performance optimization, component design.'),
(5, 4, 'Big Data Developer', 'Kuaishou',
 'Requirements: 1. 3+ years big data; 2. Spark, Flink; 3. Kafka, Hive, HDFS; 4. Data warehouse; 5. Python or Scala; 6. Real-time data warehouse preferred.')
ON CONFLICT DO NOTHING;

-- ========== 评估报告 ==========
INSERT INTO assessment_reports (resume_id, target_id, user_id, score, match_json, status, is_fallback) VALUES
(1, 1, 1, 82,
 '{"score":82,"matrix":[{"skill":"Java","required":true,"matched":true,"level":"proficient"},{"skill":"Spring Boot","required":true,"matched":true,"level":"proficient"},{"skill":"MyBatis","required":true,"matched":true,"level":"proficient"},{"skill":"Redis","required":true,"matched":true,"level":"familiar"},{"skill":"MySQL","required":true,"matched":true,"level":"proficient"},{"skill":"Microservice","required":true,"matched":false,"level":"basic"},{"skill":"Docker","required":true,"matched":true,"level":"familiar"},{"skill":"Kubernetes","required":false,"matched":false,"level":"none"}],"highlights":["Java/Spring Boot/MyBatis fully matched","E-commerce experience","Redis/MySQL rich experience"],"gaps":["Microservice experience insufficient","Kubernetes missing","High concurrency design needs strengthening"]}',
 'DONE', false),
(1, 2, 1, 65,
 '{"score":65,"matrix":[{"skill":"Java","required":true,"matched":true,"level":"proficient"},{"skill":"Microservice","required":true,"matched":true,"level":"basic"},{"skill":"Spring Cloud","required":true,"matched":true,"level":"familiar"},{"skill":"Distributed","required":true,"matched":false,"level":"basic"},{"skill":"Kubernetes","required":true,"matched":true,"level":"familiar"},{"skill":"Kafka","required":true,"matched":true,"level":"familiar"}],"highlights":["Spring Cloud experience","Kubernetes matched","Kafka matched"],"gaps":["Distributed system design insufficient","Architecture years not enough","No team management"]}',
 'DONE', false),
(3, 4, 2, 78,
 '{"score":78,"matrix":[{"skill":"Vue","required":true,"matched":true,"level":"proficient"},{"skill":"React","required":false,"matched":true,"level":"familiar"},{"skill":"Type;TypeScript","required":true,"matched":true,"level":"proficient"},{"skill":"Webpack","required":true,"matched":true,"level":"familiar"},{"skill":"Node.js","required":false,"matched":true,"level":"familiar"}],"highlights":["Vue/TypeScript fully matched","Large project experience","Node.js bonus"],"gaps":["React familiar not proficient","Performance optimization missing","Component design needs work"]}',
 'DONE', false),
(5, 5, 4, 88,
 '{"score":88,"matrix":[{"skill":"Spark","required":true,"matched":true,"level":"proficient"},{"skill":"Flink","required":true,"matched":true,"level":"proficient"},{"skill":"Kafka","required":true,"matched":true,"level":"proficient"},{"skill":"Hive","required":true,"matched":true,"level":"familiar"},{"skill":"Python","required":true,"matched":true,"level":"familiar"},{"skill":"Data Warehouse","required":true,"matched":true,"level":"familiar"}],"highlights":["Spark/Flink fully matched","Kafka rich experience","Data warehouse experience"],"gaps":["Real-time warehouse unclear","Scala not mentioned"]}',
 'DONE', true)
ON CONFLICT DO NOTHING;

-- ========== 面试会话 ==========
INSERT INTO interview_sessions (user_id, resume_id, target_id, current_round, current_question_idx, status, expire_at) VALUES
(1, 1, 1, 1, 3, 'ASKING', now() + interval '1 hour'),
(1, 1, 2, 2, 5, 'ANSWERING', now() + interval '45 minutes'),
(2, 3, 4, 3, 9, 'DONE', now() - interval '30 minutes'),
(4, 5, 5, 1, 0, 'ASKING', now() + interval '55 minutes')
ON CONFLICT DO NOTHING;

-- ========== 面试消息 ==========
INSERT INTO interview_messages (session_id, user_id, role, content, round, question_idx) VALUES
(1, 1, 'QUESTION', 'Please describe your understanding of Spring Boot and its role in microservice architecture.', 1, 0),
(1, 1, 'ANSWER', 'Spring Boot is a rapid development framework that simplifies Spring application setup through auto-configuration and convention-over-configuration. In microservices, it serves as the base framework for each service, combined with Spring Cloud for service discovery, config management, and load balancing.', 1, 0),
(1, 1, 'FEEDBACK', 'Answer is basically correct but lacks deep explanation of auto-configuration mechanism. Suggest: 1) @EnableAutoConfiguration principle; 2) starter dependency role; 3) embedded Tomcat advantages. Score: 7/10', 1, 0),
(1, 1, 'QUESTION', 'Please explain Redis persistence mechanisms, RDB vs AOF differences.', 1, 1),
(1, 1, 'ANSWER', 'Redis has two persistence methods: RDB is snapshot-based, periodically dumping memory to disk; AOF is log-based, recording each write operation. RDB recovers faster but may lose data, AOF is safer but larger files.', 1, 1),
(1, 1, 'FEEDBACK', 'Answer covers core differences but misses: 1) RDB trigger timing (save/bgsave); 2) AOF three fsync strategies; 3) Redis 4.0 hybrid persistence. Score: 6/10', 1, 1),
(1, 1, 'QUESTION', 'Why is B+ tree more suitable for databases than B tree?', 1, 2),
(1, 1, 'ANSWER', 'B+ tree non-leaf nodes only store indexes, not data, so each node holds more indexes, tree height is lower, fewer IO operations. Leaf nodes linked for efficient range queries.', 1, 2),
(1, 1, 'FEEDBACK', 'Answer accurate and concise. Add: 1) Stable query performance; 2) Leaf chain supports sequential IO; 3) Better for disk storage. Score: 8/10', 1, 2),
(1, 1, 'QUESTION', 'Please explain the difference between Docker containers and virtual machines.', 1, 3),
(1, 1, 'ANSWER', '', 1, 3),
(2, 1, 'QUESTION', 'Please explain CAP theory and how to make trade-offs in distributed systems.', 1, 0),
(2, 1, 'ANSWER', 'CAP theory states distributed systems cannot simultaneously satisfy Consistency, Availability, and Partition tolerance. With network partitions inevitable, typically choose between CP and AP.', 1, 0),
(2, 1, 'FEEDBACK', 'Answer correct but brief. Suggest: 1) Specific scenarios (CP: ZooKeeper, AP: Eureka); 2) BASE theory; 3) Eventual consistency. Score: 6/10', 1, 0),
(3, 2, 'QUESTION', 'What are the advantages of Vue3 Composition API over Options API?', 1, 0),
(3, 2, 'ANSWER', 'Composition API organizes code by logical concern rather than option type through setup function, improving readability and reusability. Custom hooks enable cross-component logic reuse. Better TypeScript support.', 1, 0),
(3, 2, 'FEEDBACK', 'Answer comprehensive and accurate. Add: 1) ref vs reactive; 2) computed and watch improvements; 3) lifecycle hook changes. Score: 9/10', 1, 0)
ON CONFLICT DO NOTHING;

-- ========== 面试报告 ==========
INSERT INTO interview_reports (session_id, user_id, rounds_json, total_score, advice) VALUES
(3, 2,
 '[{"round":1,"questions":[{"idx":0,"question":"Vue3 Composition API advantages","answer":"...","score":9,"feedback":"comprehensive and accurate"},{"idx":1,"question":"TypeScript interface vs type","answer":"...","score":7,"feedback":"basically correct"}]}]',
 76,
 'Overall good performance, solid Vue3 core understanding. Suggest strengthening: 1) TypeScript advanced types; 2) Systematic performance optimization; 3) Component design patterns.')
ON CONFLICT DO NOTHING;

-- ========== 知识库文档 ==========
INSERT INTO knowledge_docs (user_id, filename, status, chunk_count) VALUES
(1, 'Java-Interview-QA.pdf', 'DONE', 12),
(1, 'Spring-Boot-Notes.md', 'DONE', 8),
(2, 'Frontend-Interview.pdf', 'DONE', 15),
(4, 'BigData-Interview-Guide.pdf', 'DONE', 10),
(1, 'Redis-Deep-Dive.pdf', 'DONE', 6)
ON CONFLICT DO NOTHING;

-- ========== 知识库分片 ==========
INSERT INTO kb_chunks (doc_id, user_id, content) VALUES
(1, 1, 'Java HashMap internals: HashMap based on hash table, JDK8 uses array + linked list + red-black tree. When list length exceeds 8, converts to red-black tree, lookup efficiency from O(n) to O(logn).'),
(1, 1, 'Java concurrency: synchronized is JVM-level lock, ReentrantLock is API-level. synchronized auto-releases, ReentrantLock needs manual unlock. ReentrantLock supports fair lock, interruptible lock, multiple conditions.'),
(1, 1, 'JVM memory model: Heap, Stack, Method Area, Native Method Stack, PC Register. JDK8+ Method Area replaced by Metaspace using native memory.'),
(2, 1, 'Spring Boot auto-configuration: triggered by @EnableAutoConfiguration, loads config classes from META-INF/spring.factories, decides activation based on @Conditional annotations.'),
(2, 1, 'Spring Boot startup flow: 1) Create SpringApplication; 2) Infer app type; 3) Load initializers and listeners; 4) Prepare environment; 5) Create ApplicationContext; 6) refreshContext; 7) Execute Runners.'),
(3, 2, 'Vue3 reactivity: uses Proxy instead of Object.defineProperty. Proxy intercepts 13 operations, supports array index and length change detection, better performance.'),
(3, 2, 'React Hooks: useState stores state via linked list, useEffect stores side effects via linked list. Read sequentially each render, so Hooks cannot be called in conditionals.'),
(4, 4, 'Spark RDD: immutable distributed dataset, fault tolerance through Lineage. Narrow dependencies chain execution, wide dependencies require Shuffle.'),
(4, 4, 'Flink Checkpoint: distributed snapshot via Chandy-Lamport algorithm. Barrier injected from Source, propagates downstream, operator snapshots when receiving all upstream barriers.'),
(5, 1, 'Redis cluster: Redis Cluster uses 16384 hash slots, slot determined by CRC16. Master-slave + sentinel for HA, Cluster mode for horizontal scaling.')
ON CONFLICT DO NOTHING;

-- ========== API Key 配置 ==========
INSERT INTO api_keys (user_id, provider, cipher_text, base_url) VALUES
(1, 'openai', decode('0011223344556677889900aabbccddeeff', 'hex'), 'https://api.openai.com/v1'),
(3, 'openai', decode('0011223344556677889900aabbccddeeff', 'hex'), 'https://api.openai.com/v1')
ON CONFLICT (user_id) DO NOTHING;

-- ========== 用量日志 ==========
INSERT INTO usage_logs (user_id, model, task_type, input_tokens, output_tokens, duration_ms) VALUES
(1, 'gpt-4o-mini', 'PARSE', 3200, 800, 2500),
(1, 'gpt-4o', 'ASSESS', 4500, 1200, 5800),
(1, 'gpt-4o', 'INTERVIEW', 3800, 1500, 4200),
(1, 'text-embedding-3-small', 'EMBED', 500, 0, 300),
(2, 'gpt-4o-mini', 'PARSE', 2800, 600, 2100),
(2, 'gpt-4o', 'ASSESS', 4200, 1000, 5200),
(3, 'gpt-4o-mini', 'PARSE', 1500, 400, 1800),
(4, 'gpt-4o-mini', 'PARSE', 3500, 900, 2800),
(4, 'gpt-4o', 'ASSESS', 4800, 1300, 6100),
(1, 'gpt-4o-mini', 'PARSE', 3100, 750, 2400),
(1, 'gpt-4o', 'INTERVIEW', 3600, 1400, 3900),
(2, 'gpt-4o', 'INTERVIEW', 3400, 1100, 3500),
(1, 'text-embedding-3-small', 'EMBED', 450, 0, 280),
(2, 'text-embedding-3-small', 'EMBED', 380, 0, 220),
(4, 'text-embedding-3-small', 'EMBED', 520, 0, 310)
ON CONFLICT DO NOTHING;

-- ========== 通知 ==========
INSERT INTO notifications (user_id, type, title, content, is_read) VALUES
(1, 'RESUME_PARSED', 'Resume parsing complete', 'Resume "zhangsan-Java-dev.pdf" parsed successfully', false),
(1, 'REPORT_DONE', 'Assessment report complete', 'Match score: 82', false),
(1, 'REPORT_DONE', 'Assessment report complete', 'Match score: 65', true),
(2, 'RESUME_PARSED', 'Resume parsing complete', 'Resume "lisi-frontend.docx" parsed successfully', true),
(2, 'REPORT_DONE', 'Assessment report complete', 'Match score: 78', false),
(4, 'RESUME_PARSED', 'Resume parsing complete', 'Resume "wangwu-data-eng.pdf" parsed successfully', false),
(4, 'REPORT_DONE', 'Assessment report complete (baseline)', 'Match score: 88 (keyword baseline result, suggest retry)', false),
(1, 'RESUME_PARSED', 'Resume parsing complete', 'Resume "zhangsan-architect.pdf" parsed successfully', true)
ON CONFLICT DO NOTHING;