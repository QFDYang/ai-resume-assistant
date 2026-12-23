-- ===== AI 简历面试助手 建表脚本 =====
-- 执行方式：Spring Boot 启动时自动执行（spring.sql.init.mode=always），或手动 psql -f 执行
-- 知识分片向量表（vector_store）由 Spring AI PgVectorStore 自动创建，不在此声明

-- 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 用户
CREATE TABLE IF NOT EXISTS users (
  id            BIGSERIAL PRIMARY KEY,
  username      VARCHAR(64) UNIQUE NOT NULL,
  email         VARCHAR(128) UNIQUE NOT NULL,
  password_hash VARCHAR(128) NOT NULL,
  role          VARCHAR(16) NOT NULL DEFAULT 'USER',   -- USER / ADMIN
  created_at    TIMESTAMP DEFAULT now(),
  updated_at    TIMESTAMP DEFAULT now()
);

-- 简历
CREATE TABLE IF NOT EXISTS resumes (
  id           BIGSERIAL PRIMARY KEY,
  user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  filename     VARCHAR(255) NOT NULL,
  file_path    VARCHAR(512) NOT NULL,
  mime_type    VARCHAR(64),
  raw_text     TEXT,
  parsed_json  JSONB,
  parse_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',  -- PENDING/PARSING/DONE/FAILED
  parse_error  TEXT,
  is_default   BOOLEAN NOT NULL DEFAULT FALSE,
  created_at   TIMESTAMP DEFAULT now(),
  updated_at   TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_resumes_user ON resumes(user_id);

-- 目标职位（简历 1:N 职位）
CREATE TABLE IF NOT EXISTS job_targets (
  id          BIGSERIAL PRIMARY KEY,
  resume_id   BIGINT NOT NULL REFERENCES resumes(id) ON DELETE CASCADE,
  user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  title       VARCHAR(128) NOT NULL,
  company     VARCHAR(128),
  jd_text     TEXT NOT NULL,
  created_at  TIMESTAMP DEFAULT now(),
  updated_at  TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_targets_resume ON job_targets(resume_id);

-- 求职跟踪（每个目标职位最多一条）
CREATE TABLE IF NOT EXISTS job_applications (
  id              BIGSERIAL PRIMARY KEY,
  target_id       BIGINT NOT NULL UNIQUE REFERENCES job_targets(id) ON DELETE CASCADE,
  user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  stage           VARCHAR(24) NOT NULL DEFAULT 'SAVED',
  applied_at      DATE,
  next_action_at  DATE,
  notes           VARCHAR(2000),
  created_at      TIMESTAMP DEFAULT now(),
  updated_at      TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_applications_user_stage ON job_applications(user_id, stage);
CREATE INDEX IF NOT EXISTS idx_applications_next_action ON job_applications(user_id, next_action_at);

-- 评估报告
CREATE TABLE IF NOT EXISTS assessment_reports (
  id          BIGSERIAL PRIMARY KEY,
  resume_id   BIGINT NOT NULL REFERENCES resumes(id) ON DELETE CASCADE,
  target_id   BIGINT NOT NULL REFERENCES job_targets(id) ON DELETE CASCADE,
  user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  score       INT,
  match_json  JSONB,
  status      VARCHAR(16) NOT NULL DEFAULT 'PENDING',  -- PENDING/RUNNING/DONE/FAILED
  is_fallback BOOLEAN NOT NULL DEFAULT FALSE,
  error       TEXT,
  created_at  TIMESTAMP DEFAULT now(),
  updated_at  TIMESTAMP DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_assessment_reports_active_pair
  ON assessment_reports(user_id, resume_id, target_id, id) WHERE status IN ('PENDING', 'RUNNING');

-- 提交时预约，成功时结算；删除已完成报告不抹去用量。
CREATE TABLE IF NOT EXISTS assessment_quota_entries (
  id          BIGSERIAL PRIMARY KEY,
  report_id   BIGINT UNIQUE REFERENCES assessment_reports(id) ON DELETE SET NULL,
  user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  quota_day   DATE NOT NULL,
  status      VARCHAR(16) NOT NULL CHECK (status IN ('RESERVED', 'USED', 'RELEASED'))
);
CREATE INDEX IF NOT EXISTS idx_assessment_quota_user_day
  ON assessment_quota_entries(user_id, quota_day);

-- 求职准备任务
CREATE TABLE IF NOT EXISTS prep_tasks (
  id               BIGSERIAL PRIMARY KEY,
  user_id          BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  target_id        BIGINT REFERENCES job_targets(id) ON DELETE CASCADE,
  source_report_id BIGINT REFERENCES assessment_reports(id) ON DELETE SET NULL,
  title            VARCHAR(200) NOT NULL,
  description      VARCHAR(2000),
  status           VARCHAR(16) NOT NULL DEFAULT 'TODO',
  due_date         DATE,
  created_at       TIMESTAMP DEFAULT now(),
  updated_at       TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_prep_tasks_user_status ON prep_tasks(user_id, status);
CREATE INDEX IF NOT EXISTS idx_prep_tasks_target ON prep_tasks(target_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_prep_tasks_report_title
  ON prep_tasks(source_report_id, title) WHERE source_report_id IS NOT NULL;

-- 面试会话
CREATE TABLE IF NOT EXISTS interview_sessions (
  id                   BIGSERIAL PRIMARY KEY,
  user_id              BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  resume_id            BIGINT NOT NULL REFERENCES resumes(id) ON DELETE CASCADE,
  target_id            BIGINT NOT NULL REFERENCES job_targets(id) ON DELETE CASCADE,
  current_round        SMALLINT NOT NULL DEFAULT 1,    -- 1/2/3
  current_question_idx SMALLINT NOT NULL DEFAULT 0,    -- 0-9
  status               VARCHAR(16) NOT NULL DEFAULT 'IN_PROGRESS', -- IN_PROGRESS/PAUSED/FINISHED/EXPIRED
  rounds_json          JSONB,
  expire_at            TIMESTAMP NOT NULL,
  created_at           TIMESTAMP DEFAULT now(),
  updated_at           TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_sessions_user_status ON interview_sessions(user_id, status);

-- 面试最终报告
CREATE TABLE IF NOT EXISTS interview_reports (
  id           BIGSERIAL PRIMARY KEY,
  session_id   BIGINT UNIQUE NOT NULL REFERENCES interview_sessions(id) ON DELETE CASCADE,
  user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  rounds_json  JSONB,
  total_score  INT,
  advice       TEXT,
  created_at   TIMESTAMP DEFAULT now()
);

-- 知识库文档
CREATE TABLE IF NOT EXISTS knowledge_docs (
  id          BIGSERIAL PRIMARY KEY,
  user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  filename    VARCHAR(255) NOT NULL,
  status      VARCHAR(16) NOT NULL DEFAULT 'PENDING',  -- PENDING/INDEXING/DONE/FAILED
  chunk_count INT,
  created_at  TIMESTAMP DEFAULT now()
);

-- API Key（加密存）
CREATE TABLE IF NOT EXISTS api_keys (
  id            BIGSERIAL PRIMARY KEY,
  user_id       BIGINT UNIQUE NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  provider      VARCHAR(32) NOT NULL DEFAULT 'openai',
  cipher_text   BYTEA NOT NULL,    -- AES-256-GCM 密文(含 nonce+tag)
  created_at    TIMESTAMP DEFAULT now(),
  updated_at    TIMESTAMP DEFAULT now()
);

-- 用量日志
CREATE TABLE IF NOT EXISTS usage_logs (
  id            BIGSERIAL PRIMARY KEY,
  user_id       BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  model         VARCHAR(64) NOT NULL,
  task_type     VARCHAR(32) NOT NULL,   -- PARSE/ASSESS/INTERVIEW/EMBED/RERANK
  input_tokens  INT,
  output_tokens INT,
  duration_ms   INT,
  created_at    TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_usage_user_time ON usage_logs(user_id, created_at);


-- 知识库分片
CREATE TABLE IF NOT EXISTS kb_chunks (
                                         id          BIGSERIAL PRIMARY KEY,
                                         doc_id      BIGINT NOT NULL REFERENCES knowledge_docs(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content     TEXT NOT NULL,
    created_at  TIMESTAMP DEFAULT now()
    );
CREATE INDEX IF NOT EXISTS idx_kb_chunks_doc ON kb_chunks(doc_id);
CREATE INDEX IF NOT EXISTS idx_kb_chunks_user ON kb_chunks(user_id);

-- 面试消息
CREATE TABLE IF NOT EXISTS interview_messages (
                                                  id           BIGSERIAL PRIMARY KEY,
                                                  session_id   BIGINT NOT NULL REFERENCES interview_sessions(id) ON DELETE CASCADE,
    user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role         VARCHAR(16) NOT NULL,   -- QUESTION / ANSWER / FEEDBACK
    content      TEXT NOT NULL,
    round        SMALLINT,
    question_idx SMALLINT,
    created_at   TIMESTAMP DEFAULT now()
    );
CREATE INDEX IF NOT EXISTS idx_messages_session ON interview_messages(session_id);
-- ===== P0 新增表 =====

-- 通知表
CREATE TABLE IF NOT EXISTS notifications (
  id          BIGSERIAL PRIMARY KEY,
  user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  type        VARCHAR(32) NOT NULL,
  title       VARCHAR(128) NOT NULL,
  content     TEXT,
  is_read     BOOLEAN NOT NULL DEFAULT FALSE,
  created_at  TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id, is_read);

-- ===== 兼容已有表的增量变更 =====

-- api_keys 表添加 base_url 字段（支持用户自定义 API 代理地址）
ALTER TABLE api_keys ADD COLUMN IF NOT EXISTS base_url VARCHAR(256);

-- interview_sessions 表 status 默认值改为 ASKING（与代码中实际使用的状态值一致）
ALTER TABLE interview_sessions ALTER COLUMN status SET DEFAULT 'ASKING';

-- users 表添加 email_verified 字段（邮箱验证状态）
ALTER TABLE users ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- users 表添加 wechat_openid 字段（预留微信 OAuth）
ALTER TABLE users ADD COLUMN IF NOT EXISTS wechat_openid VARCHAR(64);

-- users 表添加 user_type 字段（个人/企业，预留 B 端）
ALTER TABLE users ADD COLUMN IF NOT EXISTS user_type VARCHAR(16) NOT NULL DEFAULT 'PERSONAL';