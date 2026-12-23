# AI 简历助手

面向求职准备的 LLM 应用：从 PDF/DOCX 提取简历信息，结合岗位 JD 生成匹配报告，并提供模拟面试和个人知识库。核心演示聚焦「简历解析 → 岗位匹配 → 报告生成」。

## 仓库结构

本仓库只保存源码与文档，不含 `node_modules`、`target`、`dist` 等构建产物，也不含 IDE 配置和个人简历/规划书文件。

```text
.
├── README.md                  # 项目总览与启动说明（本文件）
├── backend/                   # Java 21 / Spring Boot 后端
│   ├── pom.xml                # Maven 依赖与构建配置
│   ├── mvnw / mvnw.cmd        # Maven Wrapper
│   └── src/main/              # 业务代码、application.yaml、SQL 初始化脚本
├── frontend/                  # Vue 3 + TypeScript + Vite 前端
│   ├── package.json / package-lock.json
│   ├── vite.config.ts         # 开发代理 /api -> localhost:8080
│   └── src/                   # 视图、组件、状态管理、类型与工具
└── docs/
    ├── 开发文档.md             # 架构、模块与接口契约详述
    └── 投递演示与评测.md       # 演示、离线对照与联调步骤
```

## 功能与实现

- 简历解析：PDFBox、Apache POI 抽取文本；扫描版 PDF 可选配 OCR；Spring AI 生成结构化内容。
- 岗位匹配：模型返回技能矩阵和差距建议，调用失败时回退到明确标记的关键词基线。相同简历和岗位复用排队或运行中的报告；每日评估额度为 5 次，成功结算、失败释放预约。
- 模拟面试：SSE 推送问答和反馈；知识库使用 PgVector，按用户和文档状态过滤检索结果。

**技术栈：**Java 21、Spring Boot、Spring AI、MyBatis-Plus、PostgreSQL + PgVector、Redis；前端为 Vue 3、TypeScript、Vite、Pinia 和 Element Plus。

## 本地启动

准备 Java 21、Maven、Node.js 20+、Redis 和安装了 `vector` 扩展的 PostgreSQL。建立独立的本地开发数据库（例如 `airesume`），应用启动时会初始化表。不要把真实简历、数据库备份或密钥提交到仓库。

在后端进程环境设置：

| 变量 | 用途 |
| --- | --- |
| `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`DB_PASSWORD` | 本地 PostgreSQL 连接 |
| `JWT_SECRET` | 至少 32 字节的随机签名密钥 |
| `AES_KEY` | 恰好 32 字节的密钥，用于保护用户模型配置 |
| `OPENAI_API_KEY`、`OPENAI_BASE_URL` | 模型服务。真实模型与向量检索需要相应的聊天/嵌入能力；不要将密钥写入文件 |
| `SPRING_DATA_REDIS_HOST`、`SPRING_DATA_REDIS_PORT` | Redis，默认本机 6379 |

后端：

```sh
cd backend
mvn spring-boot:run
```

另开终端启动前端：

```sh
cd frontend
npm ci
npm run dev
```

前端默认 `http://localhost:5173`，代理 `/api` 至 `http://localhost:8080`。先注册账号，再用虚构样本上传简历、创建目标职位和生成报告。

## 验证与限制

```sh
# 在 backend 目录执行，不启动真实业务库或调用模型
mvn "-Dtest=*Test,!AiResumeApplicationTests" test
# 在 frontend 目录执行
npm run build
```

项目记录中，31 项后端测试和前端 TypeScript 检查通过。离线评测使用 6 组人工标注的虚构简历与 JD，关键词基线观察到 6 项命中、2 项漏判和 2 项无证据匹配；可以导入模型报告进行同组比较，本仓库未提供模型提升指标。

[演示、离线对照与联调步骤](docs/投递演示与评测.md)。真实 PostgreSQL 的并发评估及知识库端到端联调尚未完成。对外部署前仍需收紧模型端点与账号找回策略，并补任务恢复与流式重连验证。
