# 个人博客系统 · 技术设计文档（TECH_DESIN）

> V1.0 · 2026-12-03 · 对应 `PRD.md` V1.0 · 读者：前端开发 / 后端开发 / 测试

**一句话说明这个系统**：一个前后端分离的个人博客。前端负责页面展示与交互，后端负责账号、文章和浏览量的读写，数据统一存在 MySQL 里。用户注册登录后可以发布、编辑、删除自己的文章，任何人都能浏览文章列表和详情。

---

## 1. 技术栈选择

### 1.1 为什么这样选（先看结论）

| 层次 | 本项目选型 | 一句话理由 |
| --- | --- | --- |
| 前端 | **Vue 3 + TypeScript + Vite + Pinia + Vue Router + Element Plus** | 上手快、生态成熟、组件库自带表单/分页/上传，页面数量少时开发效率最高 |
| 后端 | **Spring Boot 3（Java 17）+ MyBatis-Plus + Spring Security + JWT** | 国内最主流的企业级组合，教程和排错资料最多，与 MySQL 配合最顺 |
| 数据库 | **MySQL 8.0（InnoDB / utf8mb4）** | 关系型数据（用户、文章、分类）天然契合，支持事务、外键、全文索引 |
| 部署 | Nginx 托管前端静态文件 + 反向代理 `/api` 到后端 Jar 包 | 一套 Nginx 搞定静态资源和接口转发，单机即可上线 |

整体架构（一眼看懂）：

```
        浏览器
          │  HTTP / JSON
          ▼
┌───────────────────────┐        ┌───────────────────────┐        ┌──────────────┐
│  前端 blog-web        │  /api  │  后端 blog-server     │  JDBC  │   MySQL 8.0  │
│  Vue 3 + Vite 打包    │ ─────► │  Spring Boot 3        │ ─────► │  库名 blog   │
│  Nginx 托管静态文件    │ ◄───── │  Controller/Service   │ ◄───── │  users/articles │
└───────────────────────┘        └───────────────────────┘        └──────────────┘
```

### 1.2 前端：市场主流方案对比

| 方案 | 常见组合 | 适合场景 | 本项目是否采用 |
| --- | --- | --- | --- |
| **Vue 3 全家桶** | Vue 3 + TS + Vite + Pinia + Vue Router + Element Plus | 中后台、内容型站点，团队协作成本低，中文资料最全 | ✅ **采用** |
| React 全家桶 | React 18 + TS + Vite/Next.js + Zustand/Redux + Ant Design | 交互复杂、需要 SSR/SEO 的站点 | 备选（若很在意 SEO，换 Next.js） |
| Nuxt 3 / Next.js | SSR 框架 | 博客要做搜索引擎收录、首屏速度优先 | 备选（V2 再上） |

**具体依赖**：

```
运行时：vue、vue-router、pinia、element-plus、axios、markdown-it、dompurify、dayjs
构建期：vite、typescript、@vitejs/plugin-vue、vue-tsc、sass、eslint、prettier
构建期（模块 9 新增，EP 按需引入）：unplugin-auto-import、unplugin-vue-components
可选：md-editor-v3（带预览的 Markdown 编辑器）
```

**为什么选 Element Plus 而不是手写组件**：本项目需要的表单校验、分页器、下拉选择、图片上传、消息提示、弹窗确认，Element Plus 全部现成，能把精力放在业务逻辑上。样式通过 CSS 变量统一覆盖，不会破坏博客的阅读感。

**Markdown 渲染方案**：正文以 Markdown 原文入库，前端用 `markdown-it` 渲染成 HTML，再由 `dompurify` 过滤一遍再插入页面——**这一步是防 XSS 的关键，不能省**。

### 1.3 后端：市场主流方案对比

| 方案 | 常见组合 | 特点 | 本项目是否采用 |
| --- | --- | --- | --- |
| **Spring Boot 3** | Java 17 + Spring Boot 3 + MyBatis-Plus + Spring Security + JWT | 生态最全、企业主流、事务与安全开箱即用 | ✅ **采用** |
| Node.js | NestJS + Prisma + MySQL | 前后端同语言，启动快，适合小团队 | 备选（更轻，但 Java 岗更主流） |
| Python | FastAPI + SQLAlchemy + MySQL | 开发快，异步性能好，AI 场景友好 | 备选 |
| Go | Gin + GORM + MySQL | 性能高、部署体积小 | 备选（生态相对少） |

**为什么不用 Spring Data JPA 而用 MyBatis-Plus**：本项目查询以「按条件分页 + 排序 + 软删除过滤」为主，SQL 可控性比 ORM 自动生成更重要；MyBatis-Plus 提供 `LambdaQueryWrapper` 和分页插件，既省代码又能看到真实 SQL。

**鉴权方案**：JWT（无状态）。登录成功返回 token，前端存 `localStorage`，之后每个请求带 `Authorization: Bearer <token>`，后端过滤器解析出 `userId` 放进请求上下文。**只依赖 token，不做 Session**，方便以后横向扩容。

### 1.4 数据库：为什么是 MySQL

- PRD 里的数据结构非常规整：用户 1 : N 文章，字段固定、关系明确，关系型数据库最合适。
- MySQL 8.0 原生支持 **JSON 字段**（存标签数组）和 **ngram 全文索引**（中文搜索），不需要额外引入 Elasticsearch。
- `utf8mb4` 保证 emoji 和生僻字正常存储；InnoDB 提供事务，删除/统计类操作安全。

版本与字符集要求：

```
MySQL >= 8.0        -- 低版本没有 ngram 全文索引和 JSON 函数
字符集 utf8mb4       -- 不要用 utf8（三字节，存不了 emoji）
排序规则 utf8mb4_unicode_ci
存储引擎 InnoDB
```

### 1.5 开发环境与运行方式

| 项 | 要求 |
| --- | --- |
| Node.js | >= 18（Vite 5 要求） |
| JDK | 17（Spring Boot 3 最低要求） |
| Maven | >= 3.8 |
| MySQL | >= 8.0 |

```bash
# 1. 初始化数据库
mysql -u root -p < sql/blog_schema.sql

# 2. 启动后端（默认 8080）
cd blog-server && mvn spring-boot:run

# 3. 启动前端（默认 5173，已代理 /api 到 8080）
cd blog-web && npm install && npm run dev
```

---

## 2. 项目结构

### 2.1 仓库总览

前后端放在同一个仓库里（monorepo），方便一个人同时改两端、一次提交：

```
personal-blog/
├── README.md                    # 项目说明、启动步骤、账号初始化
├── .gitignore                   # 忽略 node_modules / target / .env.local
├── docs/                        # 需求与设计文档
│   ├── PRD.md
│   └── TECH_DESIN.MD            # 本文档
├── sql/
│   └── blog_schema.sql          # 建库建表脚本（唯一数据源，改动需同步本文第 3 章）
├── blog-web/                    # 前端工程
└── blog-server/                 # 后端工程
```

### 2.2 前端目录（blog-web）

```
blog-web/
├── index.html                   # 唯一 HTML 入口（SPA）
├── package.json
├── vite.config.ts               # 别名 @ → src，开发代理 /api → localhost:8080
├── tsconfig.json
├── .env.development             # VITE_API_BASE=/api
├── .env.production              # VITE_API_BASE=https://你的域名/api
├── public/                      # 不参与打包的静态资源（favicon、默认封面）
└── src/
    ├── main.ts                  # 创建应用、注册 Pinia / Router；Element Plus 按需引入（不做全量注册）
    ├── App.vue                  # 全局骨架：<AppHeader> + <router-view> + <AppFooter>
    │
    ├── router/
    │   └── index.ts             # 路由表 + 登录守卫（meta.requiresAuth）
    │
    ├── api/                     # 所有网络请求，一文件一模块
    │   ├── request.ts           # axios 实例：baseURL、token 注入、统一错误提示、401 跳登录
    │   ├── auth.ts              # 注册 / 登录
    │   ├── user.ts              # 个人信息查改
    │   └── article.ts           # 文章增删改查、我的文章、分类列表
    │
    ├── stores/                  # 全局状态（Pinia）
    │   ├── user.ts              # token、当前用户信息、login/logout/fetchMe
    │   └── article.ts           # 列表分页状态（页码/分类/关键词），返回首页时保留
    │
    ├── views/                   # 页面级组件（与路由一一对应）
    │   ├── HomeView.vue         # 首页：文章列表 + 分类筛选 + 搜索 + 分页
    │   ├── ArticleDetailView.vue# 文章详情：正文渲染、浏览量、作者操作
    │   ├── ArticleEditView.vue  # 写文章 / 编辑文章（同一页面，靠路由参数区分）
    │   ├── ProfileView.vue      # 个人中心：资料编辑 + 我的文章
    │   ├── LoginView.vue        # 登录
    │   ├── RegisterView.vue     # 注册
    │   └── NotFoundView.vue     # 404
    │
    ├── components/              # 可复用组件，按用途分组
    │   ├── layout/
    │   │   ├── AppHeader.vue    # 顶部导航：Logo、菜单、登录态切换
    │   │   └── AppFooter.vue
    │   ├── article/
    │   │   ├── ArticleCard.vue  # 列表卡片：封面、标题、摘要、分类、标签、时间、浏览量
    │   │   ├── ArticleList.vue  # 卡片网格 + 骨架屏 + 空状态
    │   │   ├── CategoryFilter.vue # 分类横向筛选条
    │   │   ├── SearchBox.vue    # 搜索框（防抖 300ms）
    │   │   ├── Pagination.vue   # 分页器（封装 Element Plus）
    │   │   └── MarkdownViewer.vue # markdown-it + DOMPurify 渲染正文
    │   ├── editor/
    │   │   ├── MarkdownEditor.vue # 左写右预览
    │   │   ├── CoverUploader.vue  # 封面上传（限制 2MB / jpg,png,webp）
    │   │   └── TagInput.vue       # 标签输入（回车添加、可删除、最多 5 个）
    │   └── common/
    │       ├── EmptyState.vue     # 空数据提示（含"去写第一篇"按钮）
    │       ├── LoadingSkeleton.vue
    │       └── ConfirmDialog.vue  # 删除二次确认
    │
    ├── composables/             # 可复用的组合式逻辑
    │   ├── useAuth.ts           # isLogin / currentUser / requireLogin()
    │   ├── usePagination.ts     # page / size / total / changePage
    │   ├── useArticleEdit.ts    # 写文章/编辑页共用：表单、草稿、离开拦截、提交
    │   └── useDebounce.ts
    │
    ├── utils/
    │   ├── format.ts            # 日期格式化、浏览量格式化（1.2k）、摘要截断
    │   ├── validate.ts          # 用户名/邮箱/密码规则（与后端保持一致）
    │   └── token.ts             # localStorage 读写 token
    │
    ├── types/
    │   └── index.ts             # User / Article / PageResult / ApiResult 类型定义
    │
    ├── styles/
    │   ├── variables.css        # 设计令牌：颜色、圆角、阴影、间距、字体
    │   └── main.css             # 全局重置、Element Plus 主题覆盖、Markdown 正文样式
    │
    └── assets/
        └── images/              # logo、默认封面、空状态插画
```

**前端分层规则（避免代码写乱）**：

- 页面（`views`）只做「取数 → 组装组件 → 处理交互」，不直接写 `axios`，一律走 `api/`。
- 组件（`components`）只接收 props、抛事件，不自己发请求（`ArticleEditView` 除外，它需要上传）。
- 所有请求集中在 `api/`，统一在 `request.ts` 里处理 token 和错误提示。
- 类型定义只在 `types/index.ts`，组件间引用，避免各写一份。

### 2.3 后端目录（blog-server）

```
blog-server/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/example/blog/
    │   │   ├── BlogApplication.java        # 启动类
    │   │   │
    │   │   ├── common/                     # 通用基础设施（与业务无关）
    │   │   │   ├── Result.java             # 统一响应体 { code, message, data }
    │   │   │   ├── PageResult.java         # 分页响应 { list, total, page, size }
    │   │   │   ├── ResultCode.java         # 错误码枚举（200/400/401/403/404/500）
    │   │   │   ├── BizException.java       # 业务异常（带错误码）
    │   │   │   └── GlobalExceptionHandler.java # @RestControllerAdvice 统一异常处理
    │   │   │
    │   │   ├── config/                     # 配置类
    │   │   │   ├── SecurityConfig.java     # 放行注册/登录/公开文章接口，其余需 token
    │   │   │   ├── MybatisPlusConfig.java  # 分页插件 + 自动填充 created_at/updated_at
    │   │   │   ├── WebMvcConfig.java       # 静态资源映射（上传的图片）、CORS
    │   │   │   └── CorsConfig.java
    │   │   │
    │   │   ├── security/                   # 认证相关
    │   │   │   ├── JwtUtil.java            # 生成 / 解析 / 校验 token
    │   │   │   ├── JwtAuthFilter.java      # OncePerRequestFilter，解析 token 写入上下文
    │   │   │   └── LoginUser.java          # 当前登录用户（id / username）
    │   │   │
    │   │   ├── controller/                 # 只做参数校验 + 调用 service + 包装返回
    │   │   │   ├── AuthController.java     # /api/auth/**
    │   │   │   ├── UserController.java     # /api/users/**
    │   │   │   ├── ArticleController.java  # /api/articles/**
    │   │   │   └── UploadController.java   # /api/upload
    │   │   │
    │   │   ├── service/                    # 业务逻辑（接口）
    │   │   │   ├── AuthService.java
    │   │   │   ├── UserService.java
    │   │   │   ├── ArticleService.java
    │   │   │   └── impl/
    │   │   │       ├── AuthServiceImpl.java
    │   │   │       ├── UserServiceImpl.java
    │   │   │       └── ArticleServiceImpl.java
    │   │   │
    │   │   ├── mapper/                     # 数据访问（MyBatis-Plus BaseMapper）
    │   │   │   ├── UserMapper.java
    │   │   │   └── ArticleMapper.java      # 含全文搜索、浏览量原子自增
    │   │   │
    │   │   ├── entity/                     # 与表一一对应的实体
    │   │   │   ├── User.java
    │   │   │   └── Article.java
    │   │   │
    │   │   └── dto/                        # 请求/响应对象，绝不直接返回 entity
    │   │       ├── request/
    │   │       │   ├── RegisterRequest.java
    │   │       │   ├── LoginRequest.java
    │   │       │   ├── UpdateProfileRequest.java
    │   │       │   ├── ArticleSaveRequest.java
    │   │       │   └── ArticleQueryRequest.java  # page/size/category/keyword
    │   │       └── response/
    │   │           ├── LoginResponse.java        # token + user
    │   │           ├── UserVO.java               # 不含 password_hash
    │   │           ├── ArticleListVO.java        # 列表用，不含全文 content
    │   │           └── ArticleDetailVO.java      # 详情用，含 content、author
    │   │
    │   └── resources/
    │       ├── application.yml              # 公共配置
    │       ├── application-dev.yml          # 本地数据库、日志级别
    │       ├── application-prod.yml         # 生产数据库、上传路径
    │       └── mapper/
    │           └── ArticleMapper.xml        # 复杂 SQL（全文搜索、浏览量 +1）
    │
    └── test/java/com/example/blog/
        ├── ArticleServiceTest.java
        └── AuthServiceTest.java
```

**后端分层规则（必须遵守）**：

```
Controller  →  Service  →  Mapper  →  MySQL
 （收参校验）   （业务逻辑）  （SQL）
```

1. **Controller 不写业务**：不出现 `if` 判断权限、不拼 SQL，只做 `@Valid` 校验 + 调 service。
2. **Service 不碰 HttpServletRequest**：当前用户 id 通过方法参数传入，方便单测。
3. **entity 不出接口层**：返回给前端一律用 `VO`，避免 `password_hash` 泄露。
4. **禁止 Controller 直接调 Mapper**：跨层调用后期必乱。

### 2.4 一张表看懂「一个功能改哪些文件」

以「发布文章」为例，请求从进入系统到落库的完整链路：

| 顺序 | 文件 | 做什么 |
| --- | --- | --- |
| 1 | `views/ArticleEditView.vue` | 校验标题/正文非空，调 `api/article.ts` 的 `createArticle` |
| 2 | `api/article.ts` | `POST /api/articles`，带上 token |
| 3 | `security/JwtAuthFilter.java` | 解析 token，得到 `userId` |
| 4 | `controller/ArticleController.java` | `@Valid` 校验 `ArticleSaveRequest` |
| 5 | `service/impl/ArticleServiceImpl.java` | 补 `author_id`、默认 `status`、生成摘要 |
| 6 | `mapper/ArticleMapper.java` | `insert` 一条记录 |
| 7 | `articles` 表 | 落库，返回自增 id |
| 8 | 前端 | 拿到 id 后跳转 `/article/{id}`，并提示「发布成功」 |

---

## 3. 数据模型

### 3.1 实体关系

PRD 只有两个核心实体，关系是「一个用户写多篇文章」：

```
┌──────────────────┐            1 : N            ┌──────────────────────┐
│      users       │◄───────────────────────────│       articles       │
├──────────────────┤   users.id = articles.     ├──────────────────────┤
│ id          PK   │        author_id           │ id              PK   │
│ username    UQ   │                            │ author_id       FK   │
│ email       UQ   │                            │ title                │
│ password_hash    │                            │ content  (Markdown)  │
│ nickname         │                            │ cover                │
│ avatar           │                            │ category             │
│ status           │                            │ tags     (JSON 数组) │
│ created_at       │                            │ status (draft/pub)   │
│ updated_at       │                            │ views                │
└──────────────────┘                            │ deleted_at (软删除)  │
                                                │ created_at           │
                                                │ updated_at           │
                                                └──────────────────────┘
```

设计取舍说明（都是有意为之）：

- **不需要单独的 categories / tags 表**：分类由文章里 `category` 字符串去重得到，标签存 JSON 数组。V1 数据量小，避免多两张表和关联查询；将来分类要加描述、排序时再抽表。
- **不需要 article_tags 关联表**：同理，`tags` 用 MySQL 8 的 JSON 字段，筛选用 `JSON_CONTAINS` 即可。
- **删除用软删除**（`deleted_at`）：误删可恢复，且外键和统计数据不会断链。

### 3.2 users 表（用户）

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 用户 ID |
| `username` | VARCHAR(50) | NOT NULL, UNIQUE | 登录用用户名，4–20 位字母数字下划线 |
| `email` | VARCHAR(100) | NOT NULL, UNIQUE | 邮箱，注册时校验格式 |
| `password_hash` | VARCHAR(255) | NOT NULL | **bcrypt 哈希，禁止存明文** |
| `nickname` | VARCHAR(50) | NULL | 展示名，为空时展示 username |
| `avatar` | VARCHAR(500) | NULL | 头像 URL |
| `status` | TINYINT UNSIGNED | NOT NULL DEFAULT 1 | 1 正常 / 0 禁用（禁用后不能登录） |
| `created_at` | DATETIME | NOT NULL DEFAULT NOW | 注册时间 |
| `updated_at` | DATETIME | NOT NULL DEFAULT NOW ON UPDATE NOW | 更新时间 |

关键约束：
- `username`、`email` 都是唯一索引 → 注册时靠数据库兜底防重复，避免「先查再插」的并发漏洞（捕获 `DuplicateKeyException` 返回 409）。
- 密码用 `BCryptPasswordEncoder`，原始密码不落库、不进日志。

### 3.3 articles 表（文章）

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 文章 ID |
| `author_id` | BIGINT UNSIGNED | NOT NULL, FK → users.id | 作者 ID |
| `title` | VARCHAR(200) | NOT NULL | 标题，1–100 字（PRD 未限长，取 100 更符合阅读习惯） |
| `content` | MEDIUMTEXT | NOT NULL | **Markdown 原文**（渲染后的 HTML 不入库） |
| `cover` | VARCHAR(500) | NULL | 封面图 URL，可为空（列表用默认封面） |
| `category` | VARCHAR(50) | NULL | 分类名称，如「前端」 |
| `tags` | JSON | NULL | 标签数组，如 `["MySQL","随笔"]`，最多 5 个 |
| `status` | ENUM('draft','published') | NOT NULL DEFAULT 'draft' | 草稿 / 已发布 |
| `views` | INT UNSIGNED | NOT NULL DEFAULT 0 | 浏览次数，详情页访问 +1 |
| `deleted_at` | DATETIME | NULL | 软删除标记，NULL 表示未删除 |
| `created_at` | DATETIME | NOT NULL DEFAULT NOW | 发布时间（列表按它倒序） |
| `updated_at` | DATETIME | NOT NULL DEFAULT NOW ON UPDATE NOW | 最后编辑时间 |

索引设计与用途（每个索引都对应一条真实查询）：

| 索引 | 字段 | 服务的查询 |
| --- | --- | --- |
| `PRIMARY` | `id` | 详情页按 id 查 |
| `idx_articles_list` | `(status, deleted_at, created_at)` | 首页列表：`WHERE status='published' AND deleted_at IS NULL ORDER BY created_at DESC` |
| `idx_articles_author` | `(author_id)` | 个人中心的「我的文章」 |
| `idx_articles_category` | `(category)` | 分类筛选 |
| `ft_articles_search` | `FULLTEXT(title, content) WITH PARSER ngram` | 关键词搜索（中文必须用 ngram 解析器） |
| `fk_articles_author` | `author_id` → `users.id` | 外键，`ON DELETE CASCADE` |

> 注意：`idx_articles_list` 的字段顺序不能随意改——`status` 和 `deleted_at` 是等值条件，`created_at` 是排序条件，这个顺序才能既过滤又免排序。

### 3.4 建表 SQL

完整脚本见 `sql/blog_schema.sql`，核心部分如下（与上面的字段表严格一致）：

```sql
CREATE DATABASE IF NOT EXISTS blog
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE blog;

CREATE TABLE users (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)     NOT NULL,
  password_hash VARCHAR(255)    NOT NULL,
  email         VARCHAR(100)    NOT NULL,
  nickname      VARCHAR(50)     NULL,
  avatar        VARCHAR(500)    NULL,
  status        TINYINT UNSIGNED NOT NULL DEFAULT 1,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB COMMENT='用户表';

CREATE TABLE articles (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  author_id  BIGINT UNSIGNED NOT NULL,
  title      VARCHAR(200)    NOT NULL,
  content    MEDIUMTEXT      NOT NULL,
  cover      VARCHAR(500)    NULL,
  category   VARCHAR(50)     NULL,
  tags       JSON            NULL,
  status     ENUM('draft','published') NOT NULL DEFAULT 'draft',
  views      INT UNSIGNED    NOT NULL DEFAULT 0,
  deleted_at DATETIME        NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_articles_author (author_id),
  KEY idx_articles_category (category),
  KEY idx_articles_list (status, deleted_at, created_at),
  FULLTEXT KEY ft_articles_search (title, content) WITH PARSER ngram,
  CONSTRAINT fk_articles_author FOREIGN KEY (author_id)
    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='文章表';
```

### 3.5 核心 SQL（业务规则落到数据库）

| 场景 | SQL / 做法 | 要点 |
| --- | --- | --- |
| 文章列表 | `SELECT id,title,cover,category,tags,views,created_at FROM articles WHERE status='published' AND deleted_at IS NULL [AND category=?] [AND MATCH(title,content) AGAINST(? IN BOOLEAN MODE)] ORDER BY created_at DESC LIMIT ? OFFSET ?` | 列表不查 `content`（MEDIUMTEXT 太大），摘要由前端截断或后端截 120 字 |
| 文章详情 | `SELECT * FROM articles WHERE id=? AND deleted_at IS NULL` | 草稿仅作者本人可见，其它人访问返回 404 |
| 浏览量 +1 | `UPDATE articles SET views = views + 1 WHERE id=?` | **用自增，不要先查再写**，否则并发会丢计数 |
| 删除文章 | `UPDATE articles SET deleted_at = NOW() WHERE id=? AND author_id=?` | `author_id` 必须进 WHERE，防越权删除 |
| 编辑文章 | `UPDATE articles SET title=?,content=?,... WHERE id=? AND author_id=?` | 同上，越权返回 403 |
| 我的文章 | `WHERE author_id=? AND deleted_at IS NULL ORDER BY created_at DESC` | 包含草稿 |
| 分类列表 | `SELECT DISTINCT category FROM articles WHERE status='published' AND deleted_at IS NULL AND category IS NOT NULL` | 数据量大再换缓存或独立表 |
| 标签筛选（可选） | `WHERE JSON_CONTAINS(tags, JSON_QUOTE(?))` | PRD 未要求，预留 |

### 3.6 前后端类型约定（TypeScript）

```ts
// src/types/index.ts
export interface ApiResult<T> { code: number; message: string; data: T }
export interface PageResult<T> { list: T[]; total: number; page: number; size: number }

export interface User {
  id: number;
  username: string;
  email: string;
  nickname: string | null;
  avatar: string | null;
  createdAt: string;          // 'YYYY-MM-DD HH:mm:ss'
}

export interface Article {
  id: number;
  authorId: number;
  authorName: string;         // 联表带出，列表展示用
  title: string;
  content?: string;           // 仅详情返回
  summary?: string;           // 列表返回，后端截断
  cover: string | null;
  category: string | null;
  tags: string[];
  status: 'draft' | 'published';
  views: number;
  createdAt: string;
  updatedAt: string;
}
```

**约定**：接口统一返回 `{ code, message, data }`；`code === 200` 表示成功，`401` 前端清 token 跳登录，`403` 提示「无权操作」，`404` 跳 404 页。

---

## 4. 界面设计

### 4.1 设计原则

1. **内容优先**：博客的主角是文字。正文区域最大宽度 720–760px，行高 1.8，字号 16px。
2. **克制的视觉**：只用一个主色，其余靠留白和字重区分层级，不做花哨动效。
3. **状态齐全**：每个列表都要有「加载中 / 空 / 出错」三态，不能只做成功态。
4. **移动端可用**：单列布局，点击区域 ≥ 44px。

### 4.2 设计令牌（styles/variables.css）

| 类别 | 令牌 | 值 | 用途 |
| --- | --- | --- | --- |
| 主色 | `--color-primary` | `#4F46E5` | 按钮、链接、选中态 |
| 主色浅 | `--color-primary-light` | `#EEF2FF` | 标签底色、hover 背景 |
| 正文 | `--color-text` | `#1F2328` | 标题、正文 |
| 次要文字 | `--color-text-secondary` | `#6B7280` | 时间、浏览量、说明 |
| 边框 | `--color-border` | `#E5E7EB` | 分割线、输入框 |
| 页面底色 | `--color-bg` | `#F7F8FA` | 页面背景 |
| 卡片底色 | `--color-surface` | `#FFFFFF` | 卡片、弹窗 |
| 成功 / 警告 / 危险 | `--color-success/warning/danger` | `#16A34A` / `#D97706` / `#DC2626` | 提示、删除按钮 |
| 圆角 | `--radius-sm/md/lg` | `6px / 10px / 16px` | 输入框 / 卡片 / 大容器 |
| 阴影 | `--shadow-card` | `0 1px 3px rgba(0,0,0,.06)` | 卡片默认 |
| 阴影 hover | `--shadow-hover` | `0 6px 16px rgba(0,0,0,.10)` | 卡片悬停上浮 |
| 间距 | `--space-1…6` | `4/8/12/16/24/32px` | 统一节奏 |
| 字体 | `--font-sans` | `-apple-system, "PingFang SC", "Microsoft YaHei", sans-serif` | 界面 |
| 正文字体 | `--font-serif` | `Georgia, "Songti SC", serif`（可选） | 长文阅读 |

- 主色 `#4F46E5` 对白色对比度 4.7:1，满足 WCAG AA 正文要求。
- 断点：手机 `< 768px`（单列）、平板 `768–1023px`（2 列卡片）、桌面 `≥ 1024px`（3 列卡片，正文单列）。

### 4.3 页面与路由对照

| 页面 | 路由 | 是否需要登录 | 组件文件 |
| --- | --- | --- | --- |
| 首页（文章列表） | `/` | 否 | `HomeView.vue` |
| 文章详情 | `/article/:id` | 否 | `ArticleDetailView.vue` |
| 写文章 | `/write` | **是** | `ArticleEditView.vue` |
| 编辑文章 | `/article/:id/edit` | **是**（且必须是作者） | `ArticleEditView.vue` |
| 个人中心 | `/profile` | **是** | `ProfileView.vue` |
| 登录 | `/login` | 否 | `LoginView.vue` |
| 注册 | `/register` | 否 | `RegisterView.vue` |
| 404 | `/:pathMatch(.*)*` | 否 | `NotFoundView.vue` |

路由守卫逻辑：`meta.requiresAuth === true` 且无 token → 跳 `/login?redirect=原路径`，登录成功后回跳。

### 4.4 首页（文章列表）

```
┌──────────────────────────────────────────────────────────────────┐
│  ✒ 我的博客        首页    写文章    个人中心        [ 登录 ]    │  ← AppHeader 64px，吸顶
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│   记录技术与生活                                                  │
│   一些关于代码、产品和阅读的碎碎念                                │  ← 英雄区（可不要）
│                                                                  │
│   ┌────────────────────────────────────────────┐                 │
│   │ 🔍 搜索文章标题或内容…                     │                 │  ← SearchBox，防抖 300ms
│   └────────────────────────────────────────────┘                 │
│                                                                  │
│   全部   前端   后端   数据库   随笔                              │  ← CategoryFilter 横向滚动
│   ────                                                           │
├──────────────────────────────────────────────────────────────────┤
│  ┌────────────────┐  ┌────────────────┐  ┌────────────────┐      │
│  │  ┌──────────┐  │  │  ┌──────────┐  │  │  ┌──────────┐  │      │
│  │  │  封面图   │  │  │  │  封面图   │  │  │  │  封面图   │  │      │  ← 16:9，无图用渐变占位
│  │  └──────────┘  │  │  └──────────┘  │  │  └──────────┘  │      │
│  │  MySQL 索引    │  │  一次线上事故  │  │  Vue3 响应式   │      │  ← 标题 2 行截断
│  │  优化实录      │  │  的复盘        │  │  原理笔记      │      │
│  │  慢查询从 3s   │  │  从报警到定位  │  │  依赖收集到底  │      │  ← 摘要 2 行截断
│  │  降到 30ms…    │  │  用了 40 分钟… │  │  做了什么…     │      │
│  │  [数据库]      │  │  [后端]        │  │  [前端]        │      │  ← 分类标签（主色浅底）
│  │  12-01 👁 128  │  │  11-28 👁 302  │  │  11-25 👁 76   │      │  ← 时间 + 浏览量
│  └────────────────┘  └────────────────┘  └────────────────┘      │
│                                                                  │
│                    ‹   1   2   3   4   ›                         │  ← Pagination，每页 9 条
├──────────────────────────────────────────────────────────────────┤
│  © 2026 我的博客 · Powered by Vue 3 & Spring Boot                │
└──────────────────────────────────────────────────────────────────┘
```

交互细节：

- 搜索输入停止 300ms 后自动请求，回车立即请求；搜索时高亮关键词（可选）。
- 点击分类 → 重置到第 1 页；筛选条件同步到 URL query（`/?category=前端&page=2`），刷新和分享不丢状态。
- 卡片 hover：阴影加深 + 上移 2px + 标题变主色，`transition: 160ms`。
- 加载中：显示 3 个骨架卡片（不要用全屏 loading 遮住布局）。
- 空结果：`EmptyState` 显示「没有找到相关文章」+「清空筛选」按钮；首页无任何文章时显示「还没有文章，去写第一篇」。
- 未登录点击「写文章」→ 跳登录页，`redirect=/write`。

### 4.5 文章详情页

```
┌──────────────────────────────────────────────────────────────────┐
│  ✒ 我的博客        首页    写文章    个人中心      [头像 ▾]      │
├──────────────────────────────────────────────────────────────────┤
│              ┌────────────────────────────────────┐              │
│              │  MySQL 索引优化实录                 │              │  ← 标题 32px / 700
│              │  2026-12-01 · 数据库 · 👁 128 次     │              │  ← 元信息，14px 次要色
│              │  [MySQL] [性能优化] [慢查询]         │              │  ← 标签
│              │  ┌──────────────────────────────┐  │              │
│              │  │           封面图              │  │              │  ← 有封面才显示
│              │  └──────────────────────────────┘  │              │
│              │                                    │              │
│              │  ## 背景                            │              │  ← Markdown 渲染，行高 1.8
│              │  最近线上接口响应变慢，排查发现…    │              │
│              │                                    │              │
│              │  ```sql                            │              │  ← 代码块：浅底 + 等宽字体
│              │  EXPLAIN SELECT * FROM articles…    │              │
│              │  ```                               │              │
│              │                                    │              │
│              │  ─────────────────────────────     │              │
│              │  [ ← 返回列表 ]      [编辑] [删除]  │              │  ← 编辑/删除仅作者可见
│              └────────────────────────────────────┘              │
└──────────────────────────────────────────────────────────────────┘
```

交互细节：

- 进入页面立即调 `GET /api/articles/{id}`，后端在同一个事务里完成「查询 + views+1」，返回的 `views` 已是新值，前端无需再请求。
- 正文渲染：`markdown-it` → `DOMPurify.sanitize` → `v-html`。**禁止直接把用户输入丢给 `v-html`**。
- 代码块样式：浅灰背景、`--radius-sm`、横向滚动，不引入高亮库（V1 保持简单）。
- 删除：`ConfirmDialog` 二次确认（「删除后不可恢复」），确认后调接口，成功回到首页并提示。
- 文章不存在或已删除 → 跳 404 页；草稿被非作者访问 → 也返回 404（不暴露是否存在）。

### 4.6 写文章 / 编辑文章页

```
┌──────────────────────────────────────────────────────────────────┐
│  ✒ 我的博客        首页    写文章    个人中心      [头像 ▾]      │
├──────────────────────────────────────────────────────────────────┤
│  写文章                                          [存草稿] [发布]  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │  标题（必填，最多 100 字）                                 │  │
│  └────────────────────────────────────────────────────────────┘  │
│  分类 [ 请选择 ▾ ]   标签 [ 输入后回车 ] [MySQL ×] [随笔 ×]      │
│  封面 [ 点击上传 ]  （jpg/png/webp，≤2MB）                       │
│  ┌───────────────────────────┬────────────────────────────────┐  │
│  │  Markdown 编辑区          │  实时预览                      │  │
│  │                           │                                │  │
│  │  ## 背景                  │  背景                          │  │
│  │  最近线上接口变慢…        │  最近线上接口变慢…             │  │  ← 左右 50% 分栏
│  │                           │                                │  │
│  │  ```sql                   │  ┌──────────────────────────┐  │  │
│  │  SELECT …                 │  │ SELECT …                 │  │  │
│  │  ```                      │  └──────────────────────────┘  │  │
│  │                           │                                │  │
│  └───────────────────────────┴────────────────────────────────┘  │
│  已自动保存 12:03（本地草稿）                                    │
└──────────────────────────────────────────────────────────────────┘
```

交互细节：

- 进入页面时若有未保存的本地草稿（`localStorage` 键 `blog.draft.{articleId|new}`），提示「检测到未保存的内容，是否恢复？」。
- 输入时每 5s 把草稿写进 `localStorage`（不发请求），防止误关页面丢失。
- 「存草稿」→ `status='draft'`；「发布」→ `status='published'`。发布前校验：标题非空、正文 ≥ 10 字，否则按钮旁红字提示。
- 编辑模式：页面加载时先校验「当前用户 id === article.authorId」，不相等直接跳 403 提示，**同时后端也必须校验**（前端校验只是体验，不能当安全边界）。
- 离开页面时若有未保存修改，`onBeforeRouteLeave` 弹确认。
- 移动端：切换「编辑 / 预览」两个页签，不做分栏。

### 4.7 个人中心

```
┌──────────────────────────────────────────────────────────────────┐
│  ✒ 我的博客        首页    写文章    个人中心      [头像 ▾]      │
├──────────────────────────────────────────────────────────────────┤
│  ┌────────────────────┐  ┌─────────────────────────────────────┐ │
│  │      ( 头像 )      │  │  我的文章                 [ + 写文章 ]│ │
│  │    昵称 / username │  │  ┌───────────────────────────────┐  │ │
│  │  ✎ 编辑资料        │  │  │ 标题        分类   状态  浏览  │  │ │
│  │                    │  │  ├───────────────────────────────┤  │ │
│  │  文章 12           │  │  │ MySQL 索引… 数据库 已发布 128 │  │ │
│  │  总浏览 2,340      │  │  │ 一次事故复盘 后端  草稿   —   │  │ │
│  └────────────────────┘  │  │              [编辑] [删除]     │  │ │
│                          │  └───────────────────────────────┘  │ │
│                          │  ‹ 1 2 ›                            │ │
└──────────────────────────────────────────────────────────────────┘
```

「编辑资料」弹窗字段：昵称（选填，≤20 字）、头像（上传或填 URL）、邮箱（唯一校验）。用户名不可改（登录凭证，V1 不支持改名）。

### 4.8 登录 / 注册页

```
┌──────────────────────────────────────────────────────────────────┐
│                                                                  │
│                    ┌──────────────────────────┐                  │
│                    │      ✒ 我的博客         │                  │
│                    │                          │                  │
│                    │  用户名                  │                  │
│                    │  ┌────────────────────┐  │                  │
│                    │  └────────────────────┘  │                  │
│                    │  密码                    │                  │
│                    │  ┌────────────────────┐  │                  │
│                    │  └────────────────────┘  │                  │
│                    │  [      登  录      ]    │                  │  ← 主色实心按钮，整行宽
│                    │                          │                  │
│                    │  还没有账号？去注册      │                  │
│                    └──────────────────────────┘                  │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

- 注册页字段：用户名、邮箱、密码、确认密码。校验规则前端后端**各写一遍且规则一致**（用户名 4–20 位字母数字下划线、密码 6–20 位、邮箱格式）。
- 错误展示：表单下方内联红字（如「用户名已被占用」），不用 `alert`。
- 登录成功：写入 token + 用户信息 → 跳 `redirect` 或首页。
- 已登录访问 `/login`、`/register` → 自动跳首页。

### 4.9 组件与状态清单

| 组件 | 位置 | 关键 props / 事件 | 必须处理的状态 |
| --- | --- | --- | --- |
| `AppHeader` | layout | — / `logout` | 已登录（头像菜单）/ 未登录（登录按钮） |
| `ArticleCard` | article | `article` / `click` | 无封面（渐变占位）、长标题截断 |
| `ArticleList` | article | `list`, `loading` / — | 加载中 / 空 / 有数据 |
| `CategoryFilter` | article | `categories`, `active` / `change` | 分类过多时横向滚动 |
| `SearchBox` | article | `modelValue` / `search` | 输入中 / 清空 |
| `MarkdownViewer` | article | `content` / — | 空内容、超长代码块横向滚动 |
| `MarkdownEditor` | editor | `modelValue` / `update:modelValue` | 全屏预览、移动端页签 |
| `CoverUploader` | editor | `modelValue` / `update` | 上传中（进度）、超限报错 |
| `TagInput` | editor | `modelValue` / `update` | 达上限提示、重复标签提示 |
| `EmptyState` | common | `text`, `actionText` / `action` | — |
| `ConfirmDialog` | common | `title`, `content` / `confirm` | 确认中禁用按钮 |

### 4.10 响应式规则

| 区域 | 手机 `<768px` | 平板 `768–1023px` | 桌面 `≥1024px` |
| --- | --- | --- | --- |
| 顶部导航 | Logo + 汉堡菜单（抽屉） | 完整菜单 | 完整菜单 |
| 首页卡片 | 1 列，封面占满宽 | 2 列 | 3 列 |
| 正文宽度 | 100% - 32px | 720px 居中 | 760px 居中 |
| 编辑器 | 单栏 + 编辑/预览页签 | 分栏 | 分栏 |
| 个人中心 | 资料在上、文章列表在下 | 左右两栏 | 左 280px 固定 + 右自适应 |
| 字号 | 正文 16px / 标题 24px | 同左 | 正文 16px / 标题 32px |

---

## 5. 接口一览（前后端联调依据）

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 否 | 注册，返回 token + 用户信息 |
| POST | `/api/auth/login` | 否 | 登录，返回 token + 用户信息 |
| GET | `/api/users/me` | 是 | 当前用户资料 |
| PUT | `/api/users/me` | 是 | 修改昵称 / 头像 / 邮箱 |
| GET | `/api/articles` | 否 | 分页列表：`page,size,category,keyword` |
| GET | `/api/articles/{id}` | 否 | 详情，`views + 1`；草稿仅作者可见 |
| POST | `/api/articles` | 是 | 新建（草稿或直接发布） |
| PUT | `/api/articles/{id}` | 是 | 编辑，仅作者 |
| DELETE | `/api/articles/{id}` | 是 | 软删除，仅作者 |
| GET | `/api/articles/mine` | 是 | 我的文章（含草稿），分页 |
| GET | `/api/articles/mine/stats` | 是 | 我的文章统计，data：`{ articleCount, totalViews }`（均排除软删除，模块 8 新增） |
| GET | `/api/categories` | 否 | 已发布文章的分类去重列表 |
| POST | `/api/upload` | 是 | 图片上传，返回 URL（限 2MB、jpg/png/webp） |

统一响应示例：

```json
{ "code": 200, "message": "ok", "data": { "list": [], "total": 0, "page": 1, "size": 9 } }
```

---

## 6. 关键技术点与风险

| # | 难点 | 处理方案 |
| --- | --- | --- |
| 1 | **越权操作（最高优先级）** | 所有写操作 SQL 都带 `AND author_id = ?`，前端隐藏按钮只是体验优化；后端 Service 层再校验一次 |
| 2 | **Markdown 的 XSS** | 原文入库，渲染链路固定为 `markdown-it → DOMPurify → v-html`；禁用原始 HTML 或白名单标签；后端不做 HTML 存储 |
| 3 | **浏览量并发** | `UPDATE ... SET views = views + 1` 原子自增，禁止「读-改-写」；同一 IP 短时间重复刷新可后续用 Redis 去重（V2） |
| 4 | **中文搜索** | MySQL 默认分词对中文无效，全文索引必须 `WITH PARSER ngram`（`ngram_token_size=2`）；`MATCH ... AGAINST` 走索引，禁止 `LIKE '%关键词%'` 全表扫 |
| 5 | **分页参数被污染** | 后端强制 `page >= 1`、`1 <= size <= 50`；排序字段白名单（只允许 `created_at`），防 SQL 注入式排序 |
| 6 | **密码与 token 安全** | bcrypt 加盐哈希；JWT 有效期 7 天，密钥从环境变量读取（不写进代码）；401 前端清 token 并跳登录 |
| 7 | **软删除的坑** | 所有查询必须带 `deleted_at IS NULL`，建议在 Mapper 里统一封装，避免漏写出现在列表里 |
| 8 | **上传文件安全** | 校验后缀 + MIME + 大小，重命名存储（UUID），禁止上传可执行文件；生产环境交给 Nginx/OSS 托管 |
| 9 | **首屏 SEO（已知限制）** | V1 是 SPA，搜索引擎抓取弱。若在意收录，V1.1 换 Nuxt 3 或加预渲染；接口层不变 |
| 10 | **数据库连接与字符集** | JDBC URL 带 `useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai`，否则中文乱码、时间差 8 小时 |

**验证清单（上线前必过）**：

```bash
# 后端
mvn clean test          # 单测：注册重复、越权删除、分页边界
mvn clean package       # 打包通过

# 前端
npm run type-check      # vue-tsc --noEmit
npm run lint
npm run build           # 产物在 dist/

# 手工回归
□ 注册 → 登录 → 发文章 → 编辑 → 删除 全流程
□ A 用户尝试删除 B 用户文章 → 返回 403
□ 未登录访问 /write → 跳登录，登录后回跳
□ 搜索中文关键词能命中；分类筛选 + 翻页 + 刷新状态保持
□ 手机 375px / 平板 768px / 桌面 1440px 三档走查
```

---

## 7. 变更记录

> 记录实现过程中相对 V1.0 设计的偏离与增补；接口契约以第 5 章表格 + 本节为准。

### 模块 1–7（基础层至写文章页）

- 复杂查询统一收口在 `resources/mapper/ArticleMapper.xml`：分页列表、`MATCH ... AGAINST` ngram 搜索、我的文章、分类去重、详情、统计；全部文章 SQL 均带 `deleted_at IS NULL`，排序固定 `created_at DESC`，参数全部 `#{}` 占位。简单单表查询仍使用 MyBatis-Plus `LambdaQueryWrapper`，与 §2.3 分层约定不冲突。
- 浏览量通过 `incrViews` 一条 `UPDATE ... SET views = views + 1` 原子自增实现。
- 安全白名单按 AGENT.MD 要求落地为精确匹配：`SecurityConfig` 用正则 `^/api/articles/\d+$` 放行公开详情，`/api/articles/mine`、`/api/articles/mine/stats` 等受保护接口不会被通配规则误放行。
- 上传目录配置项为 `blog.upload-dir`（默认 `./uploads`，可用 `BLOG_UPLOAD_DIR` 覆盖），由 `WebMvcConfig` 映射为 `/uploads/**` 静态资源；开发环境 Vite 同步代理 `/uploads` 到 8080。

### 模块 8（登录注册与个人中心）

- **新增接口** `GET /api/articles/mine/stats`（需登录）：返回 `ArticleStatsVO { articleCount, totalViews }`，均排除软删除文章，供个人中心顶部统计卡片使用。第 5 章接口表已同步补登。
- 前端 `api/request.ts` 新增 `AppRequestConfig.skipErrorMessage`：置 `true` 时跳过响应拦截器的全局 `ElMessage` 弹窗，由调用方做字段内联错误（典型场景：注册/资料保存的 409 冲突）。401 处理不受该标记影响，仍统一清 token 并带 `redirect` 跳登录。
- 个人中心「我的文章」使用 `el-table` 呈现（标题 / 分类 / 状态 / 浏览量 / 创建时间 / 操作）。

### 模块 9（联调收尾）

- **Element Plus 改为按需引入**：移除 `main.ts` 中的全量 `app.use(ElementPlus)` 与全量 CSS，改用 `unplugin-auto-import`（命令式 API：ElMessage / ElMessageBox，含样式自动导入）+ `unplugin-vue-components`（模板 `el-*` 组件，含样式）；中文 locale 改由 `App.vue` 的 `ElConfigProvider` 注入。两个 unplugin 为新增开发依赖，已在 §1.2 依赖清单补登。
- **构建拆包**：`vite.config.ts` 增加 `manualChunks`（vendor-vue / vendor-markdown / vendor-utils），路由组件全部动态导入，markdown-it + DOMPurify 仅在详情/编辑页加载。实测首屏 JS gzip **170.9 KB**（硬指标 < 300 KB；模块 8 全量注册时为 379 KB），全站 JS gzip 合计 289.1 KB。
- **验收口径调整（项目方决策）**：V1 只保证 PC 宽视口浏览器正常使用，模块 9 响应式走查仅执行 1440px 一档；375/768 移动端走查与「表格小屏卡片化」改造裁剪，不新增移动端适配代码，既有响应式样式（含 AppHeader 抽屉菜单）保留不动。§6 手工回归清单中的三档走查为设计原始要求，在此注明 V1 实际裁剪情况。
- 安全自查 6 项全部通过：写操作 `author_id` 下推 SQL、未登录/非法 token 返回业务码 401（运行时已验证）；查询全覆盖 `deleted_at IS NULL`；无 `LIKE '%x%'`、无 `${}` 拼接、无前端排序字段；全站唯一 `v-html` 经过 markdown-it → DOMPurify 链路，响应 VO 不含密码哈希；上传执行后缀白名单 + MIME + 2MB 大小三重校验并 UUID 重命名，`uploads/` 在 `.gitignore`；JWT 密钥与数据库密码仅从环境变量读取，仓库无真实密钥。
- 根目录 `README.md` 补齐生产部署说明：jar 启动所需全部环境变量、Nginx 完整配置（`/api` 反代 8080、`/uploads` 静态映射、`try_files` SPA 回退）、中文乱码 / 时区差 8 小时 / 401 循环等常见问题。
