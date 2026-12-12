# 个人博客系统

前后端分离的个人博客。注册登录后可发布 / 编辑 / 删除自己的文章；访客可浏览文章列表、按分类筛选、搜索并查看详情（浏览量 +1）。

## 技术栈

| 端 | 技术 |
| --- | --- |
| 前端 `blog-web` | Vue 3 + TypeScript + Vite 5 + Pinia + Vue Router 4 + Element Plus（按需引入）+ axios + markdown-it + DOMPurify |
| 后端 `blog-server` | Java 17 + Spring Boot 3.2 + MyBatis-Plus + Spring Security + JWT（JJWT 0.12） |
| 数据库 | MySQL 8.0（utf8mb4 / ngram 全文索引） |
| 部署 | Nginx 托管前端静态文件，反向代理 `/api` 与 `/uploads` |

## 环境要求

- Node.js >= 18
- JDK 17
- Maven >= 3.8
- MySQL >= 8.0（必须 8.0+，依赖 ngram 全文分词器）
- Nginx >= 1.18（仅生产部署需要）

## 一、导入数据库

脚本会自动创建 `blog` 库（utf8mb4 / utf8mb4_unicode_ci）并建表，可重复执行：

```bash
# Linux / macOS
mysql -u root -p < sql/blog_schema.sql
```

```powershell
# Windows PowerShell
& "D:\mysql-8.0.40-winx64\bin\mysql.exe" -u root -p -e "source e:/project/个人博客系统/sql/blog_schema.sql"
```

## 二、启动后端（端口 8080）

### 开发模式

```powershell
cd blog-server
$env:BLOG_DB_PASSWORD = "你的数据库密码"   # 必填，dev 配置无默认值
# 可选：不设则使用 application.yml 中的开发占位密钥，生产严禁使用
$env:BLOG_JWT_SECRET = "至少32字节的随机字符串"
mvn spring-boot:run
```

### 生产模式（jar 独立运行）

```powershell
cd blog-server
mvn clean package -DskipTests
# 产物：target/blog-server-0.0.1-SNAPSHOT.jar

$env:BLOG_DB_PASSWORD = "你的数据库密码"
$env:BLOG_JWT_SECRET   = "至少32字节的随机字符串"   # 生产必填
$env:BLOG_DB_URL       = "jdbc:mysql://localhost:3306/blog?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
$env:BLOG_DB_USERNAME  = "root"
$env:BLOG_UPLOAD_DIR   = "D:/data/blog/uploads"    # 上传目录，需有写权限
java -jar target/blog-server-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

Linux 下改用 `export BLOG_DB_PASSWORD=...`。验证：`curl http://localhost:8080/api/articles?page=1&size=9` 返回 `{"code":200,...}`。

## 三、启动前端（端口 5173）

```bash
cd blog-web
npm install
npm run dev          # 开发，/api 与 /uploads 由 Vite 代理到 8080
```

浏览器访问 http://localhost:5173 。

生产构建：

```bash
npm run build        # 先 vue-tsc 类型检查再 vite build，产物在 dist/
npm run preview      # 本地预览生产产物
```

## 四、Nginx 生产部署

1. 将 `blog-web/dist/` 内容上传到服务器，例如 `/usr/share/nginx/blog/`。
2. 确保后端以 prod 配置运行在 8080，`BLOG_UPLOAD_DIR` 与 Nginx 静态映射指向同一目录。
3. 参考配置：

```nginx
server {
    listen       80;
    server_name  your-domain.com;

    # 前端 SPA 静态资源
    root   /usr/share/nginx/blog;
    index  index.html;

    # 接口反向代理到 Spring Boot
    location /api/ {
        proxy_pass         http://127.0.0.1:8080;
        proxy_set_header   Host              $host;
        proxy_set_header   X-Real-IP         $remote_addr;
        proxy_set_header   X-Forwarded-For   $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto $scheme;
    }

    # 上传文件静态映射（与后端 BLOG_UPLOAD_DIR 同一目录）
    location /uploads/ {
        alias /data/blog/uploads/;
        expires 7d;
        add_header Cache-Control "public";
    }

    # SPA history 路由回退，刷新非首页不报 404
    location / {
        try_files $uri $uri/ /index.html;
    }

    client_max_body_size 5m;   # 与后端 multipart 上限对齐
}
```

`nginx -t` 校验配置后 `nginx -s reload` 生效。

## 端口说明

| 服务 | 端口 |
| --- | --- |
| 前端开发服务器 | 5173 |
| 后端 API | 8080 |
| MySQL | 3306（库名 `blog`） |
| Nginx | 80 |

## 环境变量

| 变量 | 说明 | 生效范围 |
| --- | --- | --- |
| `BLOG_DB_PASSWORD` | MySQL 密码（dev/prod 均必填） | dev / prod |
| `BLOG_JWT_SECRET` | JWT 签名密钥，至少 32 字节；不设时仅使用开发占位值 | 全部环境，生产必须覆盖 |
| `BLOG_DB_URL` | 生产数据库 JDBC URL | prod |
| `BLOG_DB_USERNAME` | 生产数据库用户名 | prod |
| `BLOG_UPLOAD_DIR` | 上传文件落盘目录，默认 `./uploads` | dev / prod |

## 常见问题

### 1. 中文写入后变问号 / 乱码

- 确认库与表为 `utf8mb4`（建表脚本已指定，不要手工改成 utf8）。
- JDBC URL 必须带 `useUnicode=true&characterEncoding=utf8`。
- MySQL 服务端配置 `character-set-server=utf8mb4`，可用 `SHOW VARIABLES LIKE 'character%';` 核对。

### 2. 时间比实际差 8 小时

- JDBC URL 必须带 `serverTimezone=Asia/Shanghai`。
- 后端 Jackson 已固定 `GMT+8`（application.yml），不要随意改成 UTC。
- 检查 MySQL 会话时区：`SELECT NOW(), @@global.time_zone, @@session.time_zone;`。

### 3. 登录后频繁 401 / 在登录页循环跳转

- 前端按响应体 `code === 401` 清空 token 并跳 `/login?redirect=...`，先确认请求头是否带 `Authorization: Bearer <token>`。
- 生产环境多实例 / 重启后所有 token 失效：各实例必须使用同一个 `BLOG_JWT_SECRET`，且密钥变更会使旧 token 全部失效，属预期行为。
- Nginx 反代确认 `location /api/` 透传了 Authorization 头（上面的配置默认透传，不要加 `proxy_set_header Authorization ""`）。
- 浏览器 localStorage 中残留旧 token：清除 `blog.token` / `blog.user` 后重新登录。

### 4. 上传图片 404 或 413

- 404：检查 Nginx `alias` 目录与后端 `BLOG_UPLOAD_DIR` 是否为同一物理目录。
- 413：调大 Nginx `client_max_body_size`（后端单文件上限 2MB、请求上限 5MB）。

## 目录结构

```
├── sql/blog_schema.sql        # 建库建表脚本（唯一数据源）
├── 开发需要的文档/             # PRD、技术设计、开发提示词、AI 规范
├── blog-server/               # Spring Boot 后端
│   └── src/main/
│       ├── java/com/example/blog/   # controller / service / mapper / security ...
│       └── resources/
│           ├── application*.yml     # 配置（密钥与密码只走环境变量）
│           └── mapper/ArticleMapper.xml
└── blog-web/                  # Vue 3 前端
    └── src/
        ├── api/               # 请求统一走 request.ts 拦截器
        ├── views/  components/  composables/  stores/
        └── utils/markdown.ts  # markdown-it → DOMPurify 渲染链路
```
