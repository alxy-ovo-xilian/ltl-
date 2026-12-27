# 路跑社群活动组织与签到管理系统（ltl）

青岛恒星科技学院 · 软件工程 · 毕业设计 · 李滕龙

- 后端：Spring Boot 3.2.5 + MyBatis-Plus 3.5.7 + MySQL 8 + JDK 21 + JWT
- 前端：Vue 3 + Vite 5 + Element Plus + Pinia + Axios + ECharts
- 架构：前后端分离 B/S，JWT 鉴权，统一返回 `{code, message, data}`

## 模块（M1–M8）

M1 系统管理与用户权限 / M2 跑团与成员 / M3 活动与报名 / M4 二维码签到 /
M5 出勤统计与报表 / M6 费用管理 / M7 积分与激励 / M8 相册与公告

---

## 目录结构

```
ltl/
├── docs/       设计文档（需求、架构、数据库表字典、接口清单、状态机、ER图）
├── db/         建库建表 init.sql、种子数据 seed.sql
├── backend/    Spring Boot 后端工程（com.ltl.runclub）
└── frontend/   Vue 3 前端工程
```

---

## 快速启动（约 30 分钟）

### 1. 环境要求
| 软件 | 版本 |
|---|---|
| JDK | 17 或 21（本项目用 21 验证） |
| Maven | 3.8+（IDEA 内置 3.9.9 即可） |
| MySQL | 8.0 |
| Node.js | 18 / 20 / 24 |
| Git | 任意 |

### 2. 数据库初始化
```bash
# 建库建表（库名 runclub）
mysql -uroot -p < db/init.sql
# 导入演示数据
mysql -uroot -p < db/seed.sql
```
> 所有测试账号密码均为 **123456**（BCrypt 加密存储）。

### 3. 启动后端
```bash
# Windows 本地启动（从仓库根目录运行；需要先构建 target/runclub-1.0.0.jar）
.\backend\run-local.ps1

# 其他环境：进入 backend 后用环境变量传入数据库凭据，不要把真实密码写入配置文件
#   cd backend
#   Windows: $env:DB_PASSWORD='你的密码'; $env:DB_USERNAME='root'
#   Linux/Mac: export DB_PASSWORD='你的密码' DB_USERNAME='root'
#   mvn spring-boot:run
# 或先执行 mvn clean package -DskipTests，再运行 java -jar target/runclub-1.0.0.jar
```
- 后端端口：**8080**
- 健康检查：http://localhost:8080/api/v1/health
- 接口文档（Knife4j）：http://localhost:8080/doc.html

### 4. 启动前端
```bash
cd frontend
npm install
npm run dev
```
- 前端端口：**5173**，访问 http://localhost:5173
- 开发环境 `/api` 已代理到后端 8080，无跨域问题

### 5. 登录验证
打开 http://localhost:5173 → 用 `admin / 123456` 登录 → 进入首页。

| 账号 | 角色 | 说明 |
|---|---|---|
| admin | 平台管理员 | 可访问用户管理 |
| captain | 跑团团长 | 本跑团管理 |
| runner1~4 | 普通跑友 | 仅本人数据 |

---

## 已实现（阶段2 工程底座）

### 后端公共层（六件事）
- 统一返回 `Result{code,message,data}` + 分页 `PageResult{total,pageNum,pageSize,list}`
- 全局异常：业务异常→HTTP200+业务码；**401 未登录 / 403 无权限用 HTTP 状态码**
- JWT 登录（自定义拦截器 + 权限注解 `@RequireRole`，轻量方案）
- 令牌版本号机制（禁用/改密后旧令牌立即失效）
- 数据范围预留（`UserContext` 含当前跑团 X-Club-Id）
- 文件上传配置（预留）

### M1 用户权限模块（骨架）
- 登录 `/api/v1/auth/login`、个人中心 `/api/v1/profile`、用户分页 `/api/v1/users`（管理员）
- 密码以 BCrypt 存储，接口不返回密码字段

### 前端骨架
- 登录页、整体布局（侧边栏+顶栏+面包屑）、首页看板、用户管理列表页模板
- Axios 封装（token 自动附加、401 跳登录、403 提示、统一 code 处理）
- 路由守卫（登录校验 + 角色校验）
- 列表页模板（搜索+表格+分页+操作）

### 已验证
- 后端启动、`/api/health` 正常、Knife4j 可打开
- 登录返回 token、profile 鉴权、ADMIN 用户分页、401/403 正确、错误密码返回业务码 2001
- 前端构建通过、登录页渲染正常、经 vite 代理登录联调成功

---

## 后续（阶段3+）
按《制作流程》继续实现 M2-M8 模块，纵向切片，每模块从库表→接口→页面→测试一次打通。
