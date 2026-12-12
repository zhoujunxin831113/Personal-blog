# 个人博客系统 · 分模块开发提示词（DEV_PROMPTS）

> 用法：按顺序执行，**一次只跑一个模块**。每轮对话把「提示词」整段复制给 AI，并把 `AGENT.MD` 一起附上。
> 前置事实来源：`PRD.md`、`TECH_DESIN.MD`、`sql/blog_schema.sql`、`AGENT.MD`。冲突时以 PRD / TECH_DESIN 为准。
> 每个模块结束后必须跑验证命令并贴出结果，全绿才进下一模块。

```
模块 0  工程初始化          ── 目录 / 依赖 / 配置 / 代理
模块 1  数据库与基础层      ── 建表 / 实体 / 统一响应 / 异常 / MP 配置
模块 2  认证模块            ── 注册 / 登录 / JWT 过滤器
模块 3  用户模块            ── 个人资料查改
模块 4  文章模块（后端）    ── 增删改查 / 分页 / 搜索 / 浏览量
模块 5  前端骨架            ── 路由 / 请求封装 / store / 布局 / 令牌
模块 6  首页与详情页        ── 列表 / 筛选 / 搜索 / 分页 / Markdown
模块 7  写文章与编辑页      ── 编辑器 / 标签 / 封面上传 / 草稿
模块 8  登录注册与个人中心  ── 表单校验 / 我的文章
模块 9  联调收尾            ── 响应式 / 安全自查 / 构建 / Nginx / README
```

**依赖链**：0 → 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9。前一块未通过验收，不要开始下一块。

---

## 全局提醒（每个模块都适用）

```
【项目】个人博客系统，前后端分离。前端 blog-web（Vue 3 + TS + Vite + Pinia + Element Plus），
后端 blog-server（Java 17 + Spring Boot 3 + MyBatis-Plus + Spring Security + JWT），数据库 MySQL 8.0。

【硬约束】
1. 先读 AGENT.MD 与 TECH_DESIN.MD 对应章节，严格按其中的目录、分层、接口路径、错误码实现，不自行发挥。
2. 只改本模块涉及的文件，不顺手重构其它模块。
3. 接口统一返回 {code,message,data}；分页 data 为 {list,total,page,size}。
4. 编辑/删除文章的 SQL 必须带 AND author_id = ?，权限下推到数据库。
5. 文章查询必须带 deleted_at IS NULL；搜索用 MATCH...AGAINST（ngram），禁止 LIKE '%x%'。
6. 密码 BCrypt 加密，接口不得返回 password_hash；JWT 密钥从环境变量读，禁止硬编码。
7. 前端 Markdown 渲染必须 markdown-it → DOMPurify → v-html；颜色只能用 styles/variables.css 的 var(--color-*)。
8. 写完必须跑验证命令并贴出真实输出，失败先修；不许声称"应该没问题"。
```

---

## 模块 0：工程初始化

**前置依赖**：无（仓库内已有 `sql/blog_schema.sql`、`docs/`）。

**建/改文件**

```
blog-web/     package.json  vite.config.ts  tsconfig.json  index.html
              .env.development  .env.production  .eslintrc.cjs
blog-server/  pom.xml  application.yml  application-dev.yml  application-prod.yml
根目录        .gitignore  README.md
```

**提示词**

```
任务：搭建个人博客系统的前后端工程骨架，只做工程初始化，不写业务代码。

一、后端 blog-server
1. pom.xml：Java 17，Spring Boot 3.2.x parent；依赖 spring-boot-starter-web、validation、security、
   mybatis-plus-spring-boot3-starter（必须是 spring-boot3 版本）、mysql-connector-j、
   jjwt-api/impl/jackson 0.12.x、lombok；spring-boot-maven-plugin。
2. 启动类 com.example.blog.BlogApplication，@MapperScan("com.example.blog.mapper")。
3. application.yml：端口 8080；jackson 时区 GMT+8、日期格式 yyyy-MM-dd HH:mm:ss；
   mybatis-plus 开启 map-underscore-to-camel-case；
   jwt.secret 读 ${BLOG_JWT_SECRET:dev-only-secret-change-me-32-bytes-min}、jwt.expire-days=7；
   servlet.multipart max-file-size=2MB、max-request-size=5MB。
4. application-dev.yml：jdbc:mysql://localhost:3306/blog?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai，
   用户 root、密码读 ${BLOG_DB_PASSWORD}，日志级别 com.example.blog=debug。
5. application-prod.yml：数据库与上传目录全从环境变量读，日志只输出 info。
6. 按 TECH_DESIN.MD §2.3 建好包目录（common/config/security/controller/service/mapper/entity/dto），
   不要提前造空类，后续模块再填。

二、前端 blog-web
1. Vite 的 vue-ts 模板初始化，TypeScript strict: true，路径别名 @ → src。
2. vite.config.ts：server.port 5173；proxy '/api' → http://localhost:8080（changeOrigin: true，不 rewrite）。
3. 依赖：vue-router@4、pinia、element-plus、axios、markdown-it、dompurify、dayjs；
   开发依赖：sass、vue-tsc、eslint、prettier。
4. 脚本：dev / build（vue-tsc --noEmit && vite build）/ type-check（vue-tsc --noEmit）/ lint。
5. main.ts 注册 Pinia、Router、Element Plus（中文 locale），引入 element-plus 样式与 styles/main.css。
6. .env.development 与 .env.production 均写 VITE_API_BASE=/api（生产由 Nginx 反代）。

三、根目录
1. .gitignore：node_modules、dist、target、.idea、*.iml、.env.local、uploads、.DS_Store。
2. README.md：项目简介、技术栈、环境要求（Node 18+ / JDK 17 / Maven 3.8 / MySQL 8）、
   三步启动（导入 SQL → 启后端 → 启前端）、端口说明。

禁止：写任何 Controller/Service/页面组件；引入 Redis、JPA、Tailwind、CDN 资源。

验收命令：
  cd blog-server && mvn -q clean compile                    → BUILD SUCCESS
  cd blog-web && npm install && npm run type-check && npm run build  → 均通过
```

**验收标准**
- [ ] `mvn clean compile` 通过，`mvn spring-boot:run` 能起在 8080（访问返回 404 属正常）
- [ ] `npm run dev` 起在 5173，页面无报错；`/api/xxx` 被代理到 8080
- [ ] `npm run build` 产出 `dist/`

---

## 模块 1：数据库与后端基础层

**前置依赖**：模块 0。

**建/改文件**

```
sql/blog_schema.sql（核对/修正）
entity/User.java  entity/Article.java
mapper/UserMapper.java  mapper/ArticleMapper.java  resources/mapper/ArticleMapper.xml
common/Result.java  PageResult.java  ResultCode.java  BizException.java  GlobalExceptionHandler.java
config/MybatisPlusConfig.java
```

**提示词**

```
任务：完成后端数据层与通用基础设施，不写业务接口。

1. 核对 sql/blog_schema.sql：users / articles 两张表的字段、索引、外键必须与 TECH_DESIN.MD §3.2、§3.3
   完全一致（含 idx_articles_list (status,deleted_at,created_at)、ft_articles_search WITH PARSER ngram）。
   有差异以 TECH_DESIN.MD 为准修脚本并说明改了什么；脚本需可重复执行（IF NOT EXISTS）。

2. entity（Lombok @Data）：
   - User：id、username、passwordHash、email、nickname、avatar、status、createdAt、updatedAt
   - Article：id、authorId、title、content、cover、category、tags(String，存 JSON 原文)、
     status、views、deletedAt、createdAt、updatedAt
   - @TableName 指定表名；@TableId(type = IdType.AUTO)；
     createdAt 用 @TableField(fill = FieldFill.INSERT)，updatedAt 用 INSERT_UPDATE。

3. common：
   - Result<T>：code/message/data + success()/success(T)/error(ResultCode)/error(code,msg)。
   - PageResult<T>：list/total/page/size + of(IPage) 转换。
   - ResultCode 枚举：200 成功、400 参数错误、401 未登录、403 无权限、404 不存在、409 冲突、500 服务异常。
   - BizException extends RuntimeException（持 ResultCode + 自定义 message）。
   - GlobalExceptionHandler（@RestControllerAdvice）：
       BizException → 对应 code/message；
       MethodArgumentNotValidException → 400 + 第一条字段错误；
       DuplicateKeyException → 409 "用户名或邮箱已存在"；
       AccessDeniedException → 403；
       其它 Exception → error 日志（不含请求体敏感信息）+ 500 "服务器开小差了"。
     HTTP 状态统一 200，业务状态放 code 字段（前端拦截器按 code 判断）。

4. MybatisPlusConfig：PaginationInnerInterceptor(DbType.MYSQL) + MetaObjectHandler 自动填充
   createdAt/updatedAt。

5. mapper：
   - UserMapper extends BaseMapper<User>
   - ArticleMapper extends BaseMapper<Article>，XML 中先写：
       int incrViews(@Param("id") Long id);
       -- UPDATE articles SET views = views + 1 WHERE id = #{id} AND deleted_at IS NULL
     简单查询用 LambdaQueryWrapper，不写 XML。

禁止：写 Controller / Service；在 entity 上加业务方法；用 JPA 注解。

验收命令：mvn -q clean compile
```

**验收标准**
- [ ] 导入 SQL 后 `SHOW CREATE TABLE articles` 能看到 5 个索引，全文索引带 `WITH PARSER ngram`
- [ ] 编译通过，启动无 MyBatis 映射报错
- [ ] `Result.success()` 序列化为 `{"code":200,"message":"ok","data":...}`

---

## 模块 2：认证模块（注册 / 登录）

**前置依赖**：模块 1。

**建/改文件**

```
dto/request/RegisterRequest.java  LoginRequest.java
dto/response/LoginResponse.java  UserVO.java
service/AuthService.java  service/impl/AuthServiceImpl.java
controller/AuthController.java
security/JwtUtil.java  JwtAuthFilter.java  LoginUser.java
config/SecurityConfig.java
```

**提示词**

```
任务：实现注册与登录，并让 JWT 过滤器生效。

1. 接口（路径与出入参必须严格一致）：
   POST /api/auth/register  {username,email,password}  → data: {token,user}
   POST /api/auth/login     {username,password}        → data: {token,user}
   user 为 UserVO：id、username、email、nickname、avatar、createdAt，绝不含 passwordHash。

2. 校验：username @NotBlank @Pattern(^[a-zA-Z0-9_]{4,20}$)；email @NotBlank @Email；
   password @NotBlank @Size(min=6,max=20)。

3. 注册（Service）：
   - 先查 username、再查 email 是否存在，存在抛 BizException(409,"用户名已被占用"/"邮箱已被注册")；
     同时捕获 DuplicateKeyException 兜底并发。
   - BCryptPasswordEncoder 加密后入库，status 默认 1。
   - 注册成功直接签发 token 返回，免二次登录。

4. 登录：
   - 用户不存在或密码不匹配，统一抛 401 "用户名或密码错误"（不区分，防账号枚举）。
   - status = 0 抛 403 "账号已被禁用"。
   - 签发 token 返回。

5. JwtUtil（jjwt 0.12.x）：subject = userId，claim username，HS256，有效期 7 天，密钥从配置读；
   解析返回 LoginUser(id, username)，过期/签名错误统一抛 401，不外露具体原因。

6. JwtAuthFilter extends OncePerRequestFilter：
   - 读 Authorization: Bearer xxx，无 token 直接放行（由 SecurityConfig 决定拦截）。
   - 解析成功 → UsernamePasswordAuthenticationToken(LoginUser, null, 空权限) 放入 SecurityContext。
   - 解析失败 → 清空上下文，不抛业务异常（避免 500），交给 entryPoint 返回 401。
   - 提供静态方法 currentUserId()，供 Controller 取当前用户 id（未登录返回 null）。

7. SecurityConfig：
   - 关闭 csrf、session STATELESS、关闭 httpBasic/formLogin。
   - 放行：POST /api/auth/**、GET /api/articles（列表）、GET /api/articles/{id}（详情，id 为数字）、
     GET /api/categories、/uploads/**、OPTIONS /**。
   - 注意：**不能用 GET /api/articles/**** 通配，否则会把需要登录的 /api/articles/mine 一起放行**。
     用 HttpMethod.GET + 路径正则精确匹配（如 /api/articles/\d+），或把 /api/articles/mine 的
     authenticated 规则写在放行规则之前。
   - 其余 authenticated；entryPoint 返回 JSON {code:401,message:"请先登录"}；
     accessDeniedHandler 返回 JSON 403。
   - BCryptPasswordEncoder Bean；JwtAuthFilter 放在 UsernamePasswordAuthenticationFilter 之前。
   - CORS：允许 http://localhost:5173，方法 GET/POST/PUT/DELETE/OPTIONS，允许 Authorization 头。

禁止：token 存 Session；token 里放密码/邮箱；返回 passwordHash；用 MD5/SHA1。

验收命令：mvn -q test；启动后：
  curl -i -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" -d '{"username":"tester","email":"t@a.com","password":"123456"}'
  curl -i -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"tester","password":"wrong"}'
  curl -i -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"tester","password":"123456"}'
```

**验收标准**
- [ ] 注册返回 token 与 user（无 `passwordHash`）
- [ ] 重复用户名 → `code:409`；密码错误 → `401` 且文案「用户名或密码错误」
- [ ] 错误 token 访问受保护接口 → `401` JSON（不是 500 或 HTML 登录页）
- [ ] 库中 `password_hash` 以 `$2a$` 开头

---

## 模块 3：用户模块（个人中心资料）

**前置依赖**：模块 2。

**建/改文件**

```
service/UserService.java  service/impl/UserServiceImpl.java
controller/UserController.java
dto/request/UpdateProfileRequest.java
```

**提示词**

```
任务：当前登录用户查看与修改自己的资料。

1. 接口：
   GET /api/users/me   → UserVO
   PUT /api/users/me   {nickname?, avatar?, email?} → UserVO
   均需登录；userId 从 SecurityContext 取，禁止前端传 userId。

2. 修改逻辑：
   - nickname ≤20 字，trim 后可为空（为空时前端展示 username）。
   - avatar ≤500 字符，必须 http(s):// 或 /uploads/ 开头，否则 400。
   - email 格式校验；与他人重复抛 409 "邮箱已被注册"（查重排除自己 id）。
   - 只更新传入的非 null 字段；username 不允许修改，传了也忽略。

3. 返回一律 UserVO。

验收命令：mvn -q test；curl 带 token 调 GET、PUT，再 GET 确认生效。
```

**验收标准**
- [ ] 不带 token → 401
- [ ] 邮箱与他人重复 → 409
- [ ] 传 username 无法改名
- [ ] 响应无 `passwordHash`

---

## 模块 4：文章模块（后端，本项目最核心）

**前置依赖**：模块 3。

**建/改文件**

```
dto/request/ArticleSaveRequest.java  ArticleQueryRequest.java
dto/response/ArticleListVO.java  ArticleDetailVO.java
service/ArticleService.java  service/impl/ArticleServiceImpl.java
controller/ArticleController.java
mapper/ArticleMapper.java  resources/mapper/ArticleMapper.xml
controller/UploadController.java  config/WebMvcConfig.java
```

**提示词**

```
任务：实现文章的全部后端能力。核心模块，权限与 SQL 必须严格按要求写。

接口清单：
  GET    /api/articles        分页列表 page=1&size=9&category=&keyword=
  GET    /api/articles/{id}   详情（浏览量 +1）
  GET    /api/articles/mine   我的文章（含草稿）page&size
  POST   /api/articles        新建
  PUT    /api/articles/{id}   编辑
  DELETE /api/articles/{id}   软删除
  GET    /api/categories      分类列表

1. 请求对象：
   ArticleSaveRequest：title @NotBlank @Size(max=100)、content @NotBlank @Size(min=10)、
     cover(≤500)、category(≤50)、tags List<String> @Size(max=5)、status 仅 draft/published。
   ArticleQueryRequest：page 默认 1、size 默认 9（Service clamp：page>=1，size 1..50）、
     category、keyword（trim，≤50）。

2. 列表（过滤下推 SQL，禁止全表捞回应用层过滤）：
   SELECT a.id, a.title, a.cover, a.category, a.tags, a.views, a.created_at,
          LEFT(a.content, 200) AS summary, u.nickname, u.username
   FROM articles a JOIN users u ON u.id = a.author_id
   WHERE a.status = 'published' AND a.deleted_at IS NULL
     [AND a.category = #{category}]
     [AND MATCH(a.title, a.content) AGAINST(#{keyword} IN BOOLEAN MODE)]
   ORDER BY a.created_at DESC
   LIMIT #{size} OFFSET #{offset}
   另用同样条件 count 返回 total。列表不返回完整 content。

3. 详情：
   - 查文章（deleted_at IS NULL），不存在 404。
   - status='draft' 且 authorId != 当前用户 → 404（不暴露存在性）。
   - 成功后同事务执行 incrViews(id)，返回更新后的 views。
   - 返回 ArticleDetailVO：含 content、authorId、authorName、authorAvatar。

4. 创建：authorId 取当前登录用户（忽略前端传值）；status 缺省 'draft'；
   tags 用 Jackson 序列化成 JSON 字符串存库；返回新 id。

5. 编辑（权限下推 SQL，禁止先查后判）：
   UPDATE articles SET title=?, content=?, cover=?, category=?, tags=?, status=?, updated_at=NOW()
   WHERE id=? AND author_id=? AND deleted_at IS NULL
   影响行数 0 → 再查该 id 是否存在（含已删除）：不存在 404；存在但非本人 403。

6. 删除：UPDATE articles SET deleted_at=NOW() WHERE id=? AND author_id=? AND deleted_at IS NULL
   影响行数 0 → 同第 5 条的判定规则。

7. 我的文章：WHERE author_id=? AND deleted_at IS NULL（含草稿），created_at DESC 分页，
   返回列表 VO 且带 status。

8. 分类：SELECT DISTINCT category FROM articles
   WHERE status='published' AND deleted_at IS NULL AND category IS NOT NULL AND category<>'' ORDER BY category。

9. 上传 POST /api/upload（需登录，multipart 字段 file）：
   - 校验后缀 jpg/jpeg/png/webp、Content-Type image/*、大小 ≤2MB，任一不满足 400。
   - UUID 重命名，存 ${BLOG_UPLOAD_DIR:./uploads}/yyyy/MM/，返回 {url:"/uploads/yyyy/MM/xxx.png"}。
   - WebMvcConfig 把 /uploads/** 映射到该目录；禁止用原始文件名落盘（防路径穿越）。

10. 写方法加 @Transactional(rollbackFor = Exception.class)。
11. 所有文章 SQL 带 deleted_at IS NULL；参数 #{}；排序固定 created_at DESC，不接收前端排序参数。

验收命令：mvn -q clean package 后启动，逐条 curl 验证：
  ① 无 token 建文章 → 401
  ② 有 token 建草稿 → 200 返回 id
  ③ 列表看不到该草稿
  ④ 本人访问草稿详情 → 200，views 0→1
  ⑤ 另一个账号编辑/删除该文章 → 403，库中数据未变
  ⑥ 中文关键词搜索 → 能命中
  ⑦ category 筛选 + page=2 → 正确
  ⑧ page=0&size=999 → 被 clamp 为 page=1、size=50
  并贴出列表查询与搜索的 EXPLAIN 结果。
```

**验收标准**
- [ ] 8 条 curl 场景全符合预期
- [ ] `EXPLAIN` 列表走 `idx_articles_list`、搜索走 `ft_articles_search`
- [ ] 删除是写 `deleted_at`，非物理删除
- [ ] 并发 100 次详情，`views` 精确 +100

---

## 模块 5：前端骨架

**前置依赖**：模块 4（接口可用）。

**建/改文件**

```
src/main.ts  App.vue
router/index.ts
api/request.ts  auth.ts  user.ts  article.ts
stores/user.ts  stores/article.ts
utils/token.ts  format.ts  validate.ts  markdown.ts
types/index.ts
styles/variables.css  main.css
components/layout/AppHeader.vue  AppFooter.vue
views/NotFoundView.vue
```

**提示词**

```
任务：搭前端地基——路由、请求封装、登录态、全局布局、设计令牌。只做骨架，不做业务页面。

1. styles/variables.css：按 TECH_DESIN.MD §4.2 定义全部令牌
   （--color-primary:#4F46E5、--color-text:#1F2328、--color-text-secondary:#6B7280、
     --color-border:#E5E7EB、--color-bg:#F7F8FA、--color-surface:#fff、圆角 6/10/16px 等）。
   main.css：全局 reset、Element Plus 主色覆盖（--el-color-primary 对齐）、Markdown 正文样式
   （h2/h3/p/ul/blockquote/pre/code 间距，正文 max-width 760px、行高 1.8、图片 max-width:100%）。
   组件中禁止硬编码色值。

2. types/index.ts：ApiResult<T>、PageResult<T>、User、Article、ArticleQuery，与后端 VO 字段对齐。

3. utils：
   - token.ts：get/set/clearToken，键 blog.token，读写 try/catch。
   - validate.ts：用户名/密码/邮箱正则（与后端一致），返回中文文案。
   - format.ts：formatDate（YYYY-MM-DD）、formatRelative（x 分钟前）、truncate(text,n)。
   - markdown.ts：createMarkdown() 封装 markdown-it + DOMPurify，导出 renderMarkdown(text)，
     供编辑器预览与详情页共用（linkify、外部链接 target=_blank rel="noopener noreferrer"）。

4. api/request.ts：
   - axios.create({ baseURL: import.meta.env.VITE_API_BASE, timeout: 10000 })
   - 请求拦截注入 Authorization: Bearer <token>
   - 响应拦截：code===200 返回 data；否则 ElMessage.error(message) 并 reject；
     401 清 token、提示"登录已过期"、跳 /login?redirect=encodeURIComponent(当前 fullPath)；
     网络错误/超时统一提示"网络异常，请稍后重试"。
   - 导出 request<T>(config): Promise<T>，业务层不感知包装结构。

5. api 三件套：按 TECH_DESIN.MD §5 逐个封装并带出入参类型。
   article.ts：getArticles、getArticle、getMyArticles、createArticle、updateArticle、deleteArticle、
   getCategories、uploadImage。

6. stores/user.ts（setup 语法）：token、user、isLogin(getter)、login、register、fetchMe、logout
   （清 token+user 回首页）；有 token 时初始化自动 fetchMe，失败 logout。
   stores/article.ts：query{page,size,category,keyword}，setQuery 时改筛选必须重置 page=1。

7. router/index.ts：按 TECH_DESIN.MD §4.3 建路由，全部懒加载；
   meta.requiresAuth 标 /write、/article/:id/edit、/profile；
   beforeEach 做守卫并设 document.title；未匹配 → 404。

8. AppHeader.vue：左 Logo 回首页；中菜单（首页 / 写文章）；右侧未登录显示"登录 / 注册"，
   已登录显示头像 + 下拉（个人中心 / 退出登录）；当前路由高亮；<768px 收为汉堡菜单（ElDrawer）；
   高 64px、白底、底部 1px 边框、吸顶。
   AppFooter.vue：居中版权行，次要色。
   App.vue：Header + <router-view> + Footer，撑满最小高度。

禁止：骨架阶段写首页/详情业务逻辑；组件内 new axios；使用 any。

验收命令：npm run type-check && npm run lint && npm run build
```

**验收标准**
- [ ] 路由可跳转；未登录访问 `/write` → `/login?redirect=/write`
- [ ] 登录后刷新页面登录态保持（自动 fetchMe）
- [ ] 后端 401 时自动清 token 跳登录，只提示一次
- [ ] 断网提示「网络异常」，控制台无未捕获异常

---

## 模块 6：首页与文章详情页

**前置依赖**：模块 5。

**建/改文件**

```
views/HomeView.vue  views/ArticleDetailView.vue
components/article/ArticleCard.vue  ArticleList.vue  CategoryFilter.vue
                  SearchBox.vue  Pagination.vue  MarkdownViewer.vue
components/common/EmptyState.vue  LoadingSkeleton.vue  ConfirmDialog.vue
```

**提示词**

```
任务：实现首页文章列表与文章详情页，含筛选、搜索、分页、三态。

1. 首页 /：
   - 顶部英雄区：主标题 + 一句副标题，不做大图。
   - SearchBox：输入防抖 300ms、回车立即搜索；有关键词时显示清空按钮。
   - CategoryFilter：数据来自 GET /api/categories，首项"全部"；点击切换 category 并重置 page=1；
     选中项主色下划线；移动端横向可滚动。
   - ArticleList：卡片网格，桌面 3 列 / 平板 2 列 / 手机 1 列，每页 9 条。
   - 三态：加载中显示骨架卡片（不要全屏 loading 遮挡布局）；
     空数据用 EmptyState（有筛选时"没有找到相关文章"+清空筛选；完全无文章时"还没有文章，去写第一篇"）；
     请求失败显示错误态 + 重试。
   - 筛选条件同步 URL query（/?category=前端&page=2&keyword=vue），进入页面按 query 初始化，
     浏览器前进/后退正确还原。

2. ArticleCard：
   - 封面 16:9 object-fit: cover，无封面时用主色浅色渐变 + 首字占位。
   - 标题最多 2 行、摘要最多 2 行（line-clamp）、分类标签、日期、浏览量（图标+数字）。
   - hover：上移 2px、阴影加深、标题变主色，过渡 160ms。

3. 详情 /article/:id：
   - 标题 32px/700；元信息（日期 · 分类 · 👁 N 次）；标签列表。
   - MarkdownViewer 复用 utils/markdown.ts 的 renderMarkdown → v-html；
     代码块浅灰底可横向滚动；正文 760px 居中。
   - 底部：返回列表；当前用户 id === authorId 时显示"编辑""删除"。
   - 删除：ConfirmDialog（"删除后不可恢复，确定删除？"）→ deleteArticle → 提示 + 回首页。
   - 不存在/已删除/非本人草稿：显示"文章不存在"或跳 404。
   - 浏览量由后端详情接口完成，前端不做任何计数或二次上报。

4. 移动端按 TECH_DESIN.MD §4.10 调整字号与间距；卡片整块可点，触控区 ≥44px。

禁止：前端计算浏览量；跳过 DOMPurify；列表接口拉全文 content；手写十六进制颜色。

验收命令：npm run type-check && npm run lint && npm run build，再人工走查：
  中文搜索命中 / 切分类回第 1 页 / 翻到第 2 页刷新状态保持 / 无数据空状态 / 断网错误态。
```

**验收标准**
- [ ] 375 / 768 / 1440 三档布局正确无横向滚动
- [ ] 筛选 + 搜索 + 分页组合正确，URL 可分享
- [ ] 详情页代码块、图片不溢出，外链新窗口打开
- [ ] 非作者无编辑/删除按钮；删除后回首页且列表少一条

---

## 模块 7：写文章与编辑页

**前置依赖**：模块 6。

**建/改文件**

```
views/ArticleEditView.vue
components/editor/MarkdownEditor.vue  TagInput.vue  CoverUploader.vue
```

**提示词**

```
任务：写文章页，同一组件兼顾新建（/write）与编辑（/article/:id/edit）。

1. 表单：标题（必填 ≤100 字，显示字数）、分类（ElSelect 可输入新建 ≤50 字）、
   标签（TagInput）、封面（CoverUploader）、正文（MarkdownEditor）。
   右上角固定"存草稿""发布"，发布为主色实心按钮。

2. MarkdownEditor：左右 50/50 分栏；左侧 textarea（等宽字体）、右侧实时预览（复用 utils/markdown.ts）；
   Tab 插入两个空格；<768px 改为"编辑 / 预览"页签。

3. TagInput：回车添加、× 删除、重复拦截、最多 5 个（超出提示"最多 5 个标签"）、
   主色浅底小圆角标签。

4. CoverUploader：选图 → 校验类型（jpg/png/webp）与大小（≤2MB）→ 调 uploadImage →
   回填 url 显示缩略图 + "移除"；上传中 loading，失败提示并保留原图。

5. 新建：
   - "存草稿" → status='draft'；"发布" → status='published'，发布前校验标题非空、正文 ≥10 字，
     不满足时按钮旁红字提示并阻止请求。
   - 成功跳 /article/{id} 并提示。

6. 编辑：
   - 先 getArticle(id)；authorId !== 当前用户 id → 提示并跳首页（后端仍会校验）。
   - 回填 title/content/category/tags/cover/status。

7. 本地草稿：输入节流 5s 写 localStorage（键 blog.draft.new 或 blog.draft.{id}）；
   进入页面若有内容用 ElMessageBox 询问"检测到未保存的草稿，是否恢复？"，取消则清除；
   发布/存草稿成功后清除；onBeforeRouteLeave 有未保存修改时确认离开。

禁止：富文本编辑器替换 Markdown；图片转 base64 塞进正文；未净化直接预览。

验收命令：npm run type-check && npm run build；人工：
  新建草稿 → 个人中心可见 → 编辑发布 → 详情可见 → 标签/封面正确 → 刷新草稿提示合理。
```

**验收标准**
- [ ] 草稿不在首页出现，但出现在"我的文章"
- [ ] 标题空 / 正文 <10 字被拦并给出提示
- [ ] 上传 >2MB 或 .gif 被拒且提示中文
- [ ] 编辑他人文章被拦（前端跳转 + 后端 403）

---

## 模块 8：登录注册与个人中心

**前置依赖**：模块 7。

**建/改文件**

```
views/LoginView.vue  views/RegisterView.vue  views/ProfileView.vue
```

**提示词**

```
任务：登录页、注册页、个人中心。

1. 登录 /login：
   - 居中卡片（宽 400px，移动端 100%-32px），Logo + 标题。
   - 字段用户名、密码（可切换显示）；ElForm 校验，错误内联在字段下方。
   - 提交 login() → 成功跳 query.redirect（decode 后必须是站内相对路径，防开放重定向）或首页；
     失败显示后端 message。
   - 底部"还没有账号？去注册"，带上 redirect。

2. 注册 /register：
   - 用户名、邮箱、密码、确认密码；规则同 AGENT.MD §2.6，确认密码用自定义 validator。
   - 成功即为登录态（后端返回 token），跳首页并提示"注册成功"。
   - 409 的 message 显示在用户名/邮箱对应字段下。

3. 个人中心 /profile：
   - 左资料卡（桌面 280px 固定，移动端置顶）：头像（无则首字母圆形）、昵称（无则 username）、
     @username、注册时间、"编辑资料"；下方统计：文章数、总浏览量。
   - 右侧"我的文章"表（ElTable）：标题、分类、状态标签（已发布/草稿）、浏览量、创建时间、
     操作（编辑/删除）；数据 GET /api/articles/mine 分页 size=10；空状态"还没有文章，去写一篇"；
     删除走 ConfirmDialog，删后刷新列表与统计。
   - "编辑资料" ElDialog：昵称、邮箱、头像；保存调 PUT /api/users/me 后更新 store.user 并提示；
     邮箱冲突显示在字段下。

4. 已登录访问 /login、/register → 跳首页；退出登录清 token 与 user 并回首页。

禁止：alert 提示错误；登录成功忽略 redirect；token 存到非约定位置。

验收命令：npm run type-check && npm run lint && npm run build；人工全流程：
  注册 → 自动登录 → 写文章 → 个人中心可见 → 编辑资料 → 退出 → 重新登录。
```

**验收标准**
- [ ] 表单错误内联显示
- [ ] 注册重复用户名/邮箱在对应字段下提示
- [ ] redirect 只接受站内路径（传 `https://evil.com` 被忽略）
- [ ] 个人中心统计与列表一致

---

## 模块 9：联调收尾

**前置依赖**：模块 0–8 全部完成。

**提示词**

```
任务：全链路联调、安全自查、构建与部署文档。不新增功能。

1. 响应式走查：375 / 768 / 1440 逐页检查（首页、详情、写文章、个人中心、登录、注册），
   修横向滚动条、文字溢出、按钮遮挡；表格在小屏改卡片列表。

2. 安全自查（逐条给结论）：
   - 编辑/删除 SQL 是否都带 author_id；未登录接口是否都 401。
   - 文章查询是否都带 deleted_at IS NULL。
   - 是否存在 LIKE '%x%'、${} 拼接、前端传排序字段。
   - v-html 是否都过 DOMPurify；接口是否泄露 password_hash。
   - 上传是否校验后缀+MIME+大小并重命名；uploads 是否在 .gitignore。
   - JWT 密钥是否只在环境变量/配置，且未提交真实值。

3. 构建：
   - 后端 mvn clean package，确认 jar 可 java -jar 独立启动。
   - 前端 npm run build，检查 dist 体积（首屏 JS gzip < 300KB，必要时 Element Plus 按需引入）。

4. 交付物：
   - README.md 补齐：环境要求、SQL 导入、后端启动（含环境变量）、前端启动、
     生产部署（Nginx：托管 dist + location /api 反代 8080 + /uploads 静态映射 +
     try_files 回退 index.html）、端口、常见问题（中文乱码、时区差 8 小时、401 循环）。
   - 同步 TECH_DESIN.MD 中与实现不一致的字段/接口/目录，并在末尾加"变更记录"。

5. 输出最终验收清单，逐项标通过/未通过，附命令输出摘要。

禁止：以"优化"为名改业务逻辑；跳过失败项宣布完成。
```

**验收标准**
- [ ] 后端 jar 可独立启动；前端 dist 可由 Nginx 托管并正常访问接口
- [ ] `AGENT.MD` §3.2 的 10 项手工回归全过
- [ ] 按 README 从零能跑起来
- [ ] 安全自查 6 项均有明确结论

---

## 附录 A：单点修复提示词模板

```
【现象】<贴报错 / 错误响应 / 截图描述>
【复现步骤】1. ... 2. ... 3. ...
【期望】...
【已排查】<试过什么，结果如何>

要求：先根据报错定位根因并说明属于哪一层（前端 / 接口 / SQL / 配置），
再给一次性修复方案；不改无关文件；修完跑 <对应验证命令> 并贴输出。
同一问题修 3 次未通过就停下来说明已尝试方案，不要盲目继续改。
```

## 附录 B：新增字段 / 接口提示词模板

```
需求：给文章增加 <字段名>（用途：...）。
按顺序：① 改 sql/blog_schema.sql（需要就加索引）→ ② 改 entity → ③ 改 dto/VO →
④ 改 Mapper/XML 与真实 SQL → ⑤ 改前端 types 与表单 → ⑥ 同步 TECH_DESIN.MD §3/§5 →
⑦ 跑后端 mvn test 与前端 type-check/build。
注意：已有数据要兼容（给默认值，不加无默认值的 NOT NULL 列）。最后列出全部改动文件。
```

## 附录 C：代码审查提示词模板

```
请以高级工程师视角审查以下改动，按严重程度分级输出（阻断 / 建议 / 可选）：
1. 权限：写操作是否带 author_id？有无越权路径？
2. SQL：是否漏 deleted_at IS NULL？是否 LIKE 全表扫？是否 ${} 拼接？
3. 安全：密码/JWT 密钥/上传校验/XSS 净化是否到位？
4. 规范：是否跨层调用、返回 entity、硬编码色值与密钥？
5. 边界：空值、超长、并发、分页越界是否处理？
只报问题与文件行号，不要重写代码（除非我要求）。
```
