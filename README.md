# AI Customer Service Backend (智能客服后端系统)

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7-green.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud Alibaba](https://img.shields.io/badge/Spring%20Cloud%20Alibaba-2021.0.5-blue.svg)](https://github.com/alibaba/spring-cloud-alibaba)
[![Elasticsearch](https://img.shields.io/badge/Elasticsearch-7.x-yellow.svg)](https://www.elastic.co/)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

基于 **Spring Cloud Alibaba** 微服务架构构建的智能客服后端系统。集成 **RAG (检索增强生成)** 技术，支持 **混合检索 (向量+文本)**，接入通义千问大模型，提供高效、准确的 AI 问答服务。

---

## 系统架构 (System Architecture)

本项目采用标准的微服务分层架构：

| 模块名称 | 功能描述 | 核心技术 |
| :--- | :--- | :--- |
| **api-gateway** | 统一网关入口 | Gateway, Redis, JWT鉴权, 跨域配置 |
| **service-auth** | 用户认证服务 | JWT, Spring Security(基本), 验证码 |
| **service-chat** | 核心对话服务 | **SSE流式响应**, **DashScope(通义千问)**, 异步编排 |
| **service-knowledge** | 知识库检索服务 | **Elasticsearch**, **Hybrid Search (Vector+Text)**, **RRF融合** |
| **service-history** | 历史消息存储 | MySQL, MyBatis |
| **service-log** | 统一日志服务 | AOP, MySQL |
| **common** | 公共依赖模块 | Feign拦截器, ThreadLocal上下文传递, 全局异常处理 |

---

## 核心特性 (Key Features)

### 1. 高级 RAG 检索 (Advanced RAG)
实现了工业级的混合检索逻辑，大幅提升知识库召回准确率：
*   **混合检索 (Hybrid Search)**: 并行执行 **Vector Search (向量相似度)** 和 **Text Search (BM25文本匹配)**。
*   **RRF 融合排序**: 使用 **Reciprocal Rank Fusion (倒数排名融合)** 算法合并两路召回结果，解决单一检索的局限性。
*   **用户隔离**: 在检索层强制加入 `userId` 过滤，确保数据安全。
*   **并行加速**: 使用 `CompletableFuture` 并行执行双路召回，通过自定义 `AsyncRequestContextExecutor` 解决异步线程上下文丢失问题。

### 2. 🛡全链路安全与上下文传递
*   **网关统一鉴权**: 请求在 Gateway 进行 JWT 校验，解析出 UserID。
*   **Token 透传**: 使用 `FeignTokenInterceptor` 和 `ThreadLocal` 机制，实现 Token 和用户信息在微服务调用链中的自动透传。
*   **异步上下文安全**: 封装 `AsyncRequestContextExecutor`，确保在多线程/异步场景下 `ThreadLocal` (用户信息) 不会丢失。

### 3. 智能对话流程
*   **多轮对话**: 自动拼接历史聊天记录 (Context Window) 发送给大模型。
*   **流式输出**: 支持 Server-Sent Events (SSE) 协议，实现打字机效果。
*   **自动起名**: 首次对话根据内容自动调用 LLM 生成会话标题。

---

## 技术栈 (Tech Stack)

*   **开发语言**: Java 8+
*   **核心框架**: Spring Boot 2.7.18, Spring Cloud 2021.0.8, Spring Cloud Alibaba 2021.0.5.0
*   **数据存储**:
    *   **MySQL 8.0**: 业务数据 (用户、日志、历史消息)
    *   **Redis**: 缓存 (Token 黑名单, 验证码, 热门问答缓存)
    *   **Elasticsearch 7.x**: 向量数据库 & 倒排索引
*   **中间件**:
    *   **Nacos**: 注册中心 & 配置中心
    *   **OpenFeign**: 远程调用
*   **AI 模型**: 阿里云 DashScope (通义千问)

---

## 快速开始 (Quick Start)

### 前置要求
1.  启动 **Nacos** (单机模式或集群).
2.  启动 **MySQL**, **Redis**, **Elasticsearch**.
3.  申请 **阿里云 DashScope API Key**.

### 1. 配置 Nacos
将 `application.yml` 中的配置项迁移至 Nacos 配置中心，重点配置：
*   `spring.datasource`: MySQL 连接信息
*   `spring.redis`: Redis 连接信息
*   `spring.elasticsearch`: ES 地址
*   `dashscope.api.key`: 你的大模型 Key

### 2. 数据库初始化
执行各模块下 `resources/sql` (如有) 或根据 Entity 自动生成表结构。
*   `service-knowledge` 需要在 ES 中创建 `knowledge_index` 索引，定义 `embedding` 字段为 `dense_vector` (dims=512/1024/1536 根据你的模型决定)。

### 3. 启动服务
建议启动顺序：
1.  `api-gateway` (端口: 8080)
2.  `service-auth`
3.  `service-knowledge`
4.  `service-history`
5.  `service-chat`

### 4. 接口测试
*   **登录**: `POST /user/login` -> 获取 Token
*   **上传知识库**: `POST /knowledge/upload` (携带 Token)
*   **对话**: `POST /chat/ask` (携带 Token)

---

## 项目结构 (Project Structure)

```text
ai-customer-service-backend
├── api-gateway          # 网关
├── common               # 公共模块 (工具类, 全局配置)
├── service-auth         # 认证服务
├── service-chat         # 对话服务 (LLM 交互核心)
├── service-history      # 历史记录服务
├── service-knowledge    # 知识库服务 (ES 检索)
├── service-log          # 日志服务
└── pom.xml              # 父工程依赖管理
```

## 贡献 (Contribution)
欢迎提交 Issue 和 Pull Request！

## License
[MIT](LICENSE)
