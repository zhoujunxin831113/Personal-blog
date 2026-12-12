# AGENT.MD · AI 开发规范（个人博客系统）

> **先读本文件，再动手写代码。**
> 事实来源优先级：`PRD.md`（产品口径）> `TECH_DESIN.MD`（技术设计）> `sql/blog_schema.sql`（表结构）> 本文件（执行约束）。冲突时以上游为准，不得自行发挥。
> V1.0 · 2026-12-03 · 对应 `PRD.md` V1.0 / `TECH_DESIN.MD` V1.0

---

## 1. 项目概述

- **产品**：个人博客系统。注册登录后可发布 / 编辑 / 删除自己的文章；访客可浏览文章列表、按分类筛选、搜索、查看详情（浏览量 +1）。
- **架构**：前后端分离。前端 SPA（Vue 3 + Vite），后端 REST API（Spring Boot 3），数据存 MySQL 8.0，Nginx 托管前端并反代 `/api`。
- **技术栈**：
  - 前端 `blog-web/`：Vue 3 + TypeScript(strict) + Vite 5 + Pinia + Vue Router 4 + Element Plus + axios + markdown-it + DOMPurify + dayjs
  - 后端 `blog-server/`：Java 17 + Spring Boot 3 + MyBatis-Plus + Spring Security + JJWT + MySQL 8.0
- **范围（V1.0 只做 PRD 列出的功能）**：
  - ✅ 用户：注册、登录（JWT）、个人中心查看/编辑
  - ✅ 文章：发布、编辑、删除（仅自己的）、详情（浏览量 +1）、列表（分页 + 分类筛选 + 搜索）
  - ✅ 页面：首页、详情、写文章、个人中心、登录、注册
  - ❌ **不做**：评论、点赞、关注、草稿自动发布、多作者协作、后台管理、RSS、SEO 预渲染、图片裁剪、富文本编辑器、暗色模式、国际化。P1/P2 未经明确指令不得提前实现。
- **依赖白名单**（新增依赖须先说明理由）：
  - 前端 runtime：`vue`、`vue-router`、`pinia`、`element-plus`、`axios`、`markdown-it`、`dompurify`、`dayjs`；dev：`vite`、`typescript`、`vue-tsc`、`@vitejs/plugin-vue`、`sass`、`eslint`、`prettier`
  - 后端：`spring-boot-starter-web`、`spring-boot-starter-validation`、`spring-boot-starter-security`、`mybatis-plus-spring-boot3-starter`、`mysql-connector-j`、`jjwt`、`lombok`
  - **禁止引入**：Redis、Elasticsearch、消息队列、微服务组件、JPA/Hibernate、前端状态持久化插件、CSS 框架（Tailwind/Bootstrap）、任何在线 CDN 资源

---

## 2. 开发规范

### 2.1 目录与分层（后端）

- 目录严格按 `TECH_DESIN.MD` §2.3 落地，包名 `com.example.blog`，新增文件必须放入对应包，不在根包堆类。
- 依赖单向：`Controller → Service → Mapper → DB`。**禁止** Controller 直接调 Mapper、禁止 Mapper 调 Service。
- `entity` 只在 Service 与 Mapper 之间流转，**不得**作为接口返回值；对外一律用 `dto/response/*VO`。
- `Controller` 只做三件事：`@Valid` 收参、调 Service、`Result.success(...)` 包装。**不得**出现业务分支、SQL、权限判断。
- `Service` 不得依赖 `HttpServletRequest`；当前用户 id 由 Controller 取出后作为方法参数传入，保证可单测。
- 事务注解 `@Transactional(rollbackFor = Exception.class)` 只加在 Service 的写方法上，不加在 Controller。

### 2.2 鉴权与权限（正确性底线）

- 登录签发 JWT：payload 只放 `userId` + `username`，**禁止**放邮箱、角色、密码等敏感或易变信息；有效期 7 天；密钥从 `application.yml` 的 `${BLOG_JWT_SECRET}` 读取，**禁止硬编码**。
- 密码：`BCryptPasswordEncoder` 加密后入库，**任何日志、异常信息、接口返回都不得出现明文或哈希**。
- 过滤器白名单（`SecurityConfig`）：
  - 完全放行：`POST /api/auth/register`、`POST /api/auth/login`、`GET /api/articles`、`GET /api/articles/{id}`（id 为数字）、`GET /api/categories`
  - 其余一律需要 token；未带/失效返回 `401`
  - ⚠️ 白名单**禁止**写成 `GET /api/articles/**`，否则会把需要登录的 `/api/articles/mine` 一起放行；用 `HttpMethod.GET + 路径正则` 精确匹配，或把 `/api/articles/mine` 的 authenticated 规则前置
- **权限必须下推到 SQL**：编辑、删除的 `WHERE` 必须同时带 `id = ? AND author_id = ?`，影响行数为 0 时返回 `403`（无权限）或 `404`（不存在），不得先查出来再在 Java 里比对。
- 前端隐藏「编辑/删除」按钮只是体验优化，**不能**作为安全边界。

### 2.3 数据与 SQL

- 表结构与 `sql/blog_schema.sql` 严格一致；改字段先改 SQL 脚本，再改 `entity`，最后同步 `TECH_DESIN.MD` §3。
- 命名：表名/字段 `snake_case` 复数表名；索引 `idx_` / `uk_` / `fk_` / `ft_` 前缀；实体类 `PascalCase`，字段 `camelCase`（MyBatis-Plus 默认驼峰映射，不要手写 `@TableField` 除非字段名不匹配）。
- **软删除**：文章删除只写 `deleted_at = NOW()`。所有文章查询**必须**带 `deleted_at IS NULL`，写在 Mapper/Wrapper 里统一收口，禁止散落在 Service 手拼。
- **浏览量**：`UPDATE articles SET views = views + 1 WHERE id = ?` 原子自增。**禁止**「先 select 再 set」。
- **搜索**：用 `MATCH(title, content) AGAINST(? IN BOOLEAN MODE)` 走 `ft_articles_search`（ngram）。**禁止** `LIKE '%关键词%'`（全表扫且无法用索引）。
- **分页**：`page >= 1`、`1 <= size <= 50`，Service 层 clamp 后传给 `Page`；排序字段白名单（只允许 `created_at DESC`），禁止前端传排序字段名拼进 SQL。
- 参数一律用 `#{}` 占位，**禁止** `${}` 拼接用户输入；`ORDER BY` 动态排序必须走白名单枚举。
- 查询只取需要的列：列表接口不查 `content`（MEDIUMTEXT），只取 `id,title,cover,category,tags,views,created_at`。
- 时间统一 `DATETIME` + 服务器时区 `Asia/Shanghai`；JDBC URL 必须带 `useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai`。

### 2.4 接口约定

- 统一响应体：`{ "code": 200, "message": "ok", "data": ... }`；分页 `data` 为 `{ list, total, page, size }`。
- 错误码：`200` 成功、`400` 参数错误、`401` 未登录/token 失效、`403` 无权限、`404` 资源不存在、`409` 冲突（用户名/邮箱重复）、`500` 服务端异常。
- 异常统一由 `GlobalExceptionHandler` 捕获：`BizException` 按其错误码返回，`MethodArgumentNotValidException` 返回第一条字段错误信息，其余记日志（不含敏感信息）后返回 `500`。
- 接口路径与 `TECH_DESIN.MD` §5 一致，不得自行改名（前端 `api/` 已按此约定）。

### 2.5 前端规范

- 页面（`views`）不发 `axios` 请求，统一走 `api/*.ts`；组件（`components`）只收 props、抛事件。
- 所有请求经 `api/request.ts`：请求拦截注入 `Authorization: Bearer <token>`，响应拦截统一处理 `code !== 200`、`401` 清 token 跳登录并带 `redirect`。
- token 与用户信息存 `localStorage`（键 `blog.token` / `blog.user`），读写只走 `utils/token.ts` 与 `stores/user.ts`，组件内不直接碰 `localStorage`。
- TypeScript `strict: true`；**禁止** `any`（确实未知用 `unknown` 收窄）；接口返回类型定义集中在 `types/index.ts`。
- 路由守卫：`meta.requiresAuth === true` 且无 token → `/login?redirect=<encodeURIComponent(当前路径)>`；已登录访问 `/login`、`/register` → 重定向首页。
- 状态：全局只放 token/用户（`stores/user.ts`）与列表筛选条件（`stores/article.ts`）；页面局部状态用 `ref/reactive`，不滥用 store。
- 列表筛选条件（页码、分类、关键词）同步到 URL query，刷新和分享不丢；改筛选条件必须重置 `page = 1`。

### 2.6 界面与安全

- 视觉令牌集中在 `styles/variables.css`（主色 `#4F46E5`、文字 `#1F2328`、次要 `#6B7280`、边框 `#E5E7EB`、页面底 `#F7F8FA`、圆角 6/10/16px）；**禁止**组件内硬编码色值，一律用 `var(--color-*)`。
- 正文宽度桌面 ≥1024px 时 760px 居中，行高 1.8；断点 `<768` 单列、`768–1023` 两列、`≥1024` 三列卡片。
- 每个列表必须实现三态：**加载中（骨架屏）/ 空（EmptyState）/ 出错（重试按钮）**。
- **Markdown 渲染链路固定**：`markdown-it` 渲染 → `DOMPurify.sanitize` → `v-html`。**禁止**跳过净化、禁止直接 `v-html` 用户输入、禁止后端存渲染后的 HTML。
- 表单校验前端后端各写一遍且规则一致：用户名 4–20 位字母数字下划线、密码 6–20 位、邮箱格式、标题 1–100 字、正文 ≥10 字、标签 ≤5 个、图片 ≤2MB 且仅 jpg/png/webp。
- 触控目标 ≥44×44px；图片加 `alt`；正文图片 `max-width:100%`；`prefers-reduced-motion` 时关闭过渡动画。

### 2.7 验证命令（每个模块交付前必跑，全绿才算完成）

```bash
# 后端（在 blog-server/）
mvn -q clean compile          # 编译
mvn -q test                   # 单测
mvn -q clean package          # 打包（产出 target/*.jar）

# 前端（在 blog-web/）
npm run type-check            # vue-tsc --noEmit
npm run lint                  # eslint
npm run build                 # 产物 dist/

# 冒烟（后端已启动）
curl -i http://localhost:8080/api/articles?page=1&size=9
```

**验收铁律**：报「完成」前必须贴出实际执行结果（通过 / 失败），不得凭感觉声称通过；有失败先修，修不好如实说明。

---

## 3. 测试要求

### 3.1 后端（JUnit 5 + Mockito，Service 层为主）

必测用例：

| 模块 | 用例 |
| --- | --- |
| 注册 | 用户名重复 → 409；邮箱重复 → 409；密码短于 6 位 → 400 |
| 登录 | 密码错误 → 401 且提示「用户名或密码错误」；账号禁用 → 403 |
| 文章-创建 | 未登录 → 401；标题为空 → 400；`author_id` 必须等于当前用户 |
| 文章-编辑 | 他人文章 → 403；不存在 → 404；自己的 → 成功且 `updated_at` 变化 |
| 文章-删除 | 他人文章 → 403 且数据未被标记；自己的 → `deleted_at` 非空 |
| 文章-列表 | 只返回 `published` 且未删除；草稿不出现；分页 `page=0`、`size=999` 被 clamp |
| 文章-详情 | 已删除 → 404；草稿被非作者访问 → 404；浏览量 +1 |
| 搜索 | 中文关键词能命中；空关键词不报错；关键词含 `%`、`'` 不产生注入 |

### 3.2 前端

- 必过：`npm run type-check`、`npm run lint`、`npm run build`。
- 手工回归（每个版本走一遍）：注册 → 登录 → 发文章 → 编辑 → 删除；A 用户删 B 用户文章返回 403；未登录访问 `/write` 跳登录并回跳；搜索中文能命中；分类筛选 + 翻页 + 刷新状态保持；375/768/1440px 三档布局不错位。

---

## 4. 代码风格

- 命名：Java 类 `PascalCase`、方法/变量 `camelCase`、常量 `UPPER_SNAKE`；Vue 组件文件 `PascalCase.vue`、composable `useXxx.ts`、api 函数用动词开头（`getArticles`、`createArticle`、`updateArticle`、`deleteArticle`）。
- 注释只写「为什么」，不写「是什么」；复杂 SQL 在 Mapper XML 上方注明用途与索引。
- 单个方法 ≤ 50 行、单个 Vue 文件 ≤ 300 行；超了就拆组件或抽 composable。
- 不使用魔法值：错误码用 `ResultCode` 枚举，分类默认值、分页大小等用常量。
- 提交信息：`feat: 文章列表分页` / `fix: 越权删除返回 403` / `refactor: 抽出 request 拦截器`。

---

## 5. 禁止事项（违反即返工）

1. ❌ 明文密码、硬编码 JWT 密钥或数据库密码（一律走环境变量 / `application-*.yml`）
2. ❌ 接口直接返回 `entity`（会泄露 `password_hash`）
3. ❌ 编辑/删除先查后判权限而不把 `author_id` 写进 `WHERE`
4. ❌ `LIKE '%x%'` 做搜索、`${}` 拼接任何用户输入、前端传排序字段
5. ❌ 文章查询漏 `deleted_at IS NULL`
6. ❌ 浏览量「读-改-写」
7. ❌ 前端 `v-html` 未过 DOMPurify
8. ❌ 组件内硬编码色值、绕过 `api/request.ts` 直接 new axios
9. ❌ 提交 `node_modules/`、`target/`、`dist/`、`.env.local`、`uploads/`
10. ❌ 未跑验证命令就声称「已完成」；未告知就顺手改其它模块

---

## 6. AI 执行流程

1. **读**：`PRD.md` → `TECH_DESIN.MD` 对应章节 → 本文件。
2. **定范围**：一次只做一个模块（见 `DEV_PROMPTS.MD`），先列出要改/新增的文件清单。
3. **写**：按分层写，先接口后实现；新增字段先改 SQL。
4. **验**：跑 §2.7 命令，失败先定位根因再一次修好；同一问题修 3 次未果立即停下说明情况。
5. **报**：一句话说清改了哪些文件、验证结果、遗留问题。不输出大段调试日志。
6. **收尾**：模块完成后同步更新 `TECH_DESIN.MD` 中受影响的字段/接口说明。
