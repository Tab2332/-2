# 极客租 GeekRent · 基于 Spring Boot + Redis 的电脑租赁系统

> 毕业设计项目：电脑租赁系统是一个创新的项目，旨在为用户提供便捷的电脑租赁服务。平台通过技术手段提升电脑租赁行业的服务水平，为用户提供更加便捷、高效的租赁体验，同时也为租赁公司带来更高的运营效率和市场竞争力。

系统采用前后端分离架构：后端 **Spring Boot 2.7 + MyBatis-Plus + MySQL 8 + Redis 5**，前端 **Vue 3 + Vite + Element Plus + Pinia + ECharts**。围绕「浏览选机 → 在线预约 → 模拟支付 → 审核发货 → 租赁中/续租 → 归还验收 → 押金结算 → 评价」完整业务闭环设计，Redis 承担验证码、登录令牌白名单、热点缓存、原子库存扣减、分布式锁、防重令牌、ZSet 热门排行榜、业务流水号等职责。

---

## 一、功能清单

### 1. 用户端（前台）

| 模块 | 功能 |
| --- | --- |
| 用户管理 | 图形验证码注册、登录、退出；个人资料（头像/昵称/手机/邮箱/性别）修改；修改密码后全部旧令牌立即失效；个人中心展示订单数与消费统计 |
| 电脑浏览与筛选 | 首页推荐、热搜词；按关键词、分类、品牌、日租金区间、仅看有货筛选；综合/人气/评分/价格/最新排序；分页；独立「人气榜」页（`/rank`）以领奖台 + 热度条展示 Redis ZSet 累计成交排行 |
| 电脑详情 | 规格参数、标签、实时可租库存、累计租赁次数、用户评价与平台回复；收藏/取消收藏 |
| 在线预约 | 选择起租日期（今天起 90 天内）与租赁天数（1–365 天，含 3/7/15/30 天快捷选项），实时估算租金+押金，确认收货信息后提交订单 |
| 订单管理 | 我的订单按状态筛选；待支付继续支付/取消；待审核取消（全额退款）；租赁中申请续租、申请归还；待归还查看进度；已完成发表评价；订单详情抽屉（状态时间线、费用明细、支付/退款/归还/评价记录） |
| 支付集成 | 模拟支付宝 / 微信支付；待支付订单 30 分钟倒计时，超时由定时任务自动取消并释放库存；续租单独生成支付单；退款生成红色冲抵流水 |
| 归还与售后 | 服务中心：FAQ 帮助中心（搜索、热门话题）、在线工单（租机咨询/故障报修/服务投诉/产品建议，可关联订单）与客服对话、关闭工单 |
| 公告与收藏 | 首页查看置顶/最新公告并增加浏览量；我的收藏列表 |

### 2. 管理端（后台 `/admin`）

| 模块 | 功能 |
| --- | --- |
| 数据看板 | 核心 KPI（累计净营收、订单总数、租赁中、待办事项）；近 30 天净营收柱状图 + 订单量折线图；分类占比环形图、订单状态分布条形图、热门机型排行（Redis ZSet）；最近订单快捷查看；支持强制刷新统计 |
| 用户管理 | 搜索/按状态筛选；查看订单数、累计消费、最近登录；禁用/启用账号（禁用立即踢下线）；重置密码为 `123456` |
| 分类管理 | 分类新增、编辑（图标/描述/排序）、删除（分类下有电脑时禁止删除） |
| 电脑管理 | 多条件筛选；新增/编辑电脑（基础信息、核心配置、价格押金、库存、封面图、标签、介绍）；上架/下架；删除（存在订单时禁止删除） |
| 订单管理 | 按状态快捷页签筛选、订单号/收件人/电脑名称搜索；审核通过（库存转为已租出、累计租赁 +1、ZSet 热度 +1）；审核拒绝（填写原因，自动全额退款并回补库存）；归还验收结算（逾期费、损坏赔偿、押金退还/补缴试算）；订单详情抽屉 |
| 支付流水 | 按支付单号、订单号、业务类型（订单支付/续租支付/退款）、状态筛选查询 |
| 评价管理 | 评价分页检索、平台回复、删除（重算电脑评分） |
| 维护记录 | 定期保养/故障维修/清洁消毒记录的新增、编辑、标记完成、删除 |
| 客服与帮助 | 工单列表（待处理角标）、对话处理抽屉（回复、关闭）；常见问题 FAQ 的新增、编辑、启停、删除 |
| 公告管理 | 发布、编辑、置顶、草稿/发布状态切换、删除 |
| 首页内容统计 | 公告、FAQ 均写入 Redis 缓存，后台变更后自动失效 |

---

## 二、技术栈

| 层次 | 技术 |
| --- | --- |
| 后端框架 | Spring Boot 2.7.18、Spring MVC、Bean Validation、Spring Scheduling |
| 持久层 | MyBatis-Plus 3.5.5、MySQL 8.0、HikariCP |
| 缓存 / 中间件 | Redis 5（Lettuce 连接池）、Lua 脚本、Redis ZSet |
| 安全 | JJWT 0.11.5（JWT）+ Redis 令牌白名单、BCrypt 密码加密、拦截器角色鉴权（`@AdminOnly` 注解 + `/api/admin/**` 双重校验）、CORS 来源可配置（默认仅本机开发地址） |
| 接口风格 | RESTful JSON，统一 `{code,message,data}` 响应，见第五节接口清单 |
| 前端 | Vue 3.5、Vite 6、Vue Router 4、Pinia 2、Axios、Element Plus 2、ECharts 5、dayjs |
| 字体 / 视觉 | Space Grotesk + Noto Sans SC、自绘 12 张电脑插画 SVG，硬件租赁通行证（Rental Pass）设计语言 |
| 测试 | 自研端到端接口冒烟测试脚本（Node.js，52 项断言，含 10 路并发防超卖测试） |

---

## 三、系统架构

```
┌────────────────────────────────────────────────────────────────────┐
│                     浏览器（Vue 3 + Element Plus）                   │
│  用户端：首页 / 找电脑 / 详情 / 确认订单 / 支付 / 我的订单 / 收藏 / 个人中心 / 服务中心 │
│  管理端：看板 / 电脑 / 分类 / 订单 / 支付流水 / 用户 / 维护 / 客服 / 公告 / 评价      │
│  Axios 拦截器：自动携带 Bearer Token；401 清空登录态并跳转登录页                    │
└───────────────────────────────┬────────────────────────────────────┘
                                │ /api （Vite 开发代理 → http://localhost:8080）
┌───────────────────────────────▼────────────────────────────────────┐
│                    Spring Boot 后端（端口 8080）                      │
│  AuthInterceptor：解析 JWT → Redis 校验白名单 → Role 校验（/api/admin/**）│
│  Controller → Service → Mapper(MyBatis-Plus) → MySQL                 │
│  GlobalExceptionHandler 统一异常；Result/PageResult 统一响应           │
│  OrderTimeoutTask 定时任务：每分钟关闭超时未支付订单                      │
│  DataInitializer：首次启动自动建表并写入演示数据                        │
└───────────────┬────────────────────────────────┬───────────────────┘
                │                                │
        ┌───────▼────────┐               ┌───────▼────────┐
        │  MySQL 8.0     │               │  Redis 5       │
        │  computer_rental│              │  rental:* 键空间 │
        │  14 张业务表     │              │  缓存/令牌/库存/排行 │
        └────────────────┘               └────────────────┘
```

### 目录结构

```
xm2/
├── backend/                              # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── resources/
│       │   ├── application.yml           # 端口、数据源、Redis、JWT、业务参数
│       │   └── schema.sql                # 14 张表 DDL（启动自动执行，幂等）
│       └── java/com/rental/
│           ├── RentalApplication.java
│           ├── common/                   # Result、PageResult、BizException、全局异常、订单状态、字典、事务工具
│           ├── config/                   # WebConfig(CORS/拦截器)、MybatisPlusConfig、BCrypt、Jackson 时间格式
│           ├── security/                 # JwtUtil、TokenService、AuthInterceptor、LoginUser、UserContext
│           ├── redis/                    # RedisKeys、CacheService、DistributedLock、StockRedisService、HotRankService
│           ├── entity/  mapper/  dto/  vo/
│           ├── service/                  # Auth/User/Category/Computer/Payment/Order/AdminOrder/Review/Maintenance/Ticket/Stats/Announcement/Faq
│           ├── controller/               # 用户端 9 个控制器
│           │   └── admin/                # 管理端 11 个控制器
│           ├── task/OrderTimeoutTask.java
│           └── init/DataInitializer.java
├── frontend/                             # Vue 3 前端
│   ├── vite.config.js  index.html  package.json
│   ├── public/images/pc-01.svg ~ pc-12.svg
│   └── src/
│       ├── api/         http.js（拦截器）、index.js（全部接口）
│       ├── stores/auth.js
│       ├── router/index.js               # 路由 + 登录/管理员守卫
│       ├── layouts/                      # UserLayout、AdminLayout
│       ├── components/                   # BrandLogo、UserAvatar、ComputerCard、OrderStatusPill、OrderDetailDrawer、EmptyBlock
│       ├── views/                        # 用户端 11 个页面（含人气榜 HotRank）
│       │   └── admin/                    # 管理端 10 个页面
│       ├── styles/                       # base.css 设计变量、element.css 主题覆盖
│       └── utils/                        # auth、constants、format
├── scripts/
│   ├── smoke-test.js                     # 端到端接口测试（含并发防超卖）
│   └── generate-art.js                   # 生成电脑插画 SVG
├── sql/rental_system.sql                 # 完整 SQL 导出（建库 + 14 张表 + 干净演示数据；后端首次启动也会自动初始化）
├── docs/系统设计说明.md                    # 架构、数据库、Redis、核心流程、接口清单
├── docs/五人分工与答辩指南.md               # 五人分工、每人核心功能、逐人讲解与答辩问答、时间分配（最新）
├── docs/代码讲解稿.md                      # 按一条交易主线串讲代码的答辩讲稿（约 12 分钟 + 3 分钟精简版）
├── docs/四人分工与答辩指南.md               # 早期四人版分工参考
├── .gitignore                            # Git 忽略规则（依赖、构建产物、本地工具目录）
├── .claude/launch.json                   # 本地预览启动配置（可选）
├── .tools/                               # 本地运行辅助（便携 Redis、npm 缓存、日志），非交付必需
└── README.md
```

---

## 四、Redis 应用设计

所有 Key 以 `rental:` 为前缀（定义见 `RedisKeys.java`）。

| Key | 类型 | TTL | 用途 |
| --- | --- | --- | --- |
| `rental:captcha:{uuid}` | String | 2 分钟 | 图形算术验证码答案，一次性使用（校验后立即删除，无论对错） |
| `rental:token:{jti}` | String | 24 小时（与 JWT 一致） | 登录令牌白名单，退出/禁用/改密后删除即失效 |
| `rental:user:tokens:{userId}` | Set | 24 小时 | 用户全部令牌 jti，支持一键踢下线 |
| `rental:computer:detail:{id}` | String(JSON) | 30 分钟 + 随机 0–5 分钟抖动 | 电脑详情缓存；不存在的 id 写入空值哨兵 `__NULL__`（60 秒）防穿透 |
| `rental:computer:hot` | String(JSON) | 5 分钟 | 首页热门推荐列表 |
| `rental:computer:brands` | String(JSON) | 10 分钟 | 品牌筛选项 |
| `rental:announcements` / `rental:faqs` | String(JSON) | 10 分钟 | 公告列表 / 常见问题列表 |
| `rental:stats:dashboard` | String(JSON) | 2 分钟 | 管理端数据看板统计结果；`?refresh=true` 可强制失效重算 |
| `rental:stock:{computerId}` | String(数字) | 24 小时 | 实时可租库存；未命中时从数据库懒加载（`SETNX`） |
| `rental:lock:stock:{computerId}` | String | 短租约（毫秒） | 下单分布式锁：`SET NX PX` 自旋等待，Lua 比较 token 后解锁 |
| `rental:order:submit:{token}` | String | 10 分钟 | 下单防重令牌：Lua 原子校验并删除，防止重复提交 |
| `rental:hot:rank` | ZSet | 永久（启动时按 DB 校正） | 热门租赁排行榜，member=电脑 ID，score=累计租赁次数；审核通过时 `ZINCRBY` |
| `rental:seq:order:{yyyyMMdd}` | String | 48 小时 | 订单号自增序列（`RO` + 日期 + 序号 + 随机位） |
| `rental:seq:payment:{yyyyMMdd}` | String | 48 小时 | 支付单号序列（`PAY` + …） |
| `rental:seq:ticket:{yyyyMMdd}` | String | 48 小时 | 工单号序列（`TK` + …） |

**一致性策略**

- 写操作在数据库事务提交后（`TxUtils.afterCommit`）再删除/刷新缓存，避免脏读；所有缓存采用 **Cache-Aside + 失效** 模式。
- 电脑详情的库存字段读取时会用 Redis 中的实时库存覆盖（`applyLiveStock`），避免缓存详情展示过期库存。
- 库存扣减：`Redis Lua 原子扣减（GET + 判断 + DECRBY）` 为第一道闸门，数据库条件更新 `UPDATE computer_stock SET available = available - 1 WHERE computer_id = ? AND available >= 1` 为第二道兜底；事务失败时 `restore` 回补 Redis 库存。
- 下单链路：**防重令牌（Lua 原子校验删除）→ 分布式锁（按电脑维度）→ Redis 原子扣库存 → 数据库条件扣库存 + 写订单 + 写待支付流水**，数据库异常时补偿回补 Redis 库存并释放，保证不超卖、不重复下单。

---

## 五、性能与工程优化

| 方向 | 优化措施 |
| --- | --- |
| 数据库查询 | 管理端用户列表原先逐行统计订单数与累计消费（一页 10 人需 21 次 SQL），改为 `selectUserOrderCounts` / `sumNetRevenueByUsers` 两条 `GROUP BY` 聚合 SQL 一次取回（降为 3 次）；订单列表的待支付流水、评价、用户均批量查询，避免 N+1；统计报表按时间段一次查出后在内存按日聚合 |
| Redis 访问 | 热门/推荐列表的实时库存由逐条 `HAS/GET` 改为一次 `MGET` 批量读取，缺失的 key 才懒加载回源（12 条电脑由 12–24 次往返降为 1 次）；批量删除缓存使用 `SCAN` 游标 |
| ECharts 按需加载 | 看板由 `import * as echarts from 'echarts'` 改为按需引入 `echarts/core` + `BarChart / LineChart / PieChart` + `Grid / Tooltip / Legend / AxisPointer` + `CanvasRenderer`，ECharts 产物由约 1,000 KB 降至约 519 KB（gzip 175 KB），且仅进入管理端看板路由时加载 |
| 图标按需注册 | 前端只注册项目实际使用的 29 个 Element Plus 图标（原为整套 800+ 图标全局注册），Element Plus 产物减少约 139 KB |
| 分包与缓存 | Vite 将第三方依赖拆分为 `vendor-vue`、`vendor-element`、`vendor-echarts`、`vendor` 独立 chunk，业务页面按路由懒加载（入口业务代码仅约 14 KB），业务迭代不影响第三方包长缓存 |
| 交互细节 | 图表折线启用 `smoothMonotone` 避免平滑曲线越界为负值；统一的加载态、空状态与错误提示；图标按钮补充无障碍标签 |

---

## 六、接口概览

统一响应：`{ "code": 200, "message": "success", "data": ... }`。异常同时返回对应的 HTTP 状态码，响应体 `code` 与 HTTP 状态码一致（400 参数/业务/重复提交、401 未登录或令牌失效、403 无权限、404 接口不存在、405 请求方式不支持、500 系统异常）；前端拦截器按 HTTP 状态统一提示，401 自动清除登录态并跳转登录页。

**公开接口**：`POST /api/auth/register`、`POST /api/auth/login`（`GET /api/auth/captcha` 获取验证码）；`GET /api/computers`、`/api/computers/hot`、`/api/computers/hot-rank`、`/api/computers/brands`、`/api/computers/{id}`、`/api/categories`、`/api/announcements`、`/api/faqs`（携带令牌时会附带 `favorited` 收藏状态）。

**用户端（需登录）**

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/logout` | 退出登录（删除当前令牌） |
| GET / PUT | `/api/user/profile` | 个人资料（含订单统计）/ 修改资料 |
| PUT | `/api/user/password` | 修改密码（踢出全部令牌） |
| GET | `/api/user/favorites` | 我的收藏 |
| POST | `/api/user/favorites/{computerId}` | 收藏 / 取消收藏 |
| GET | `/api/orders/submit-token` | 获取下单防重令牌 |
| POST | `/api/orders` | 创建订单（`computerId, days, startDate, receiverName, receiverPhone, receiverAddress, remark, submitToken`） |
| GET | `/api/orders` | 我的订单分页（`status` 可选） |
| GET | `/api/orders/{id}` | 订单详情（支付/归还/评价记录） |
| POST | `/api/orders/{id}/cancel` | 取消订单（待支付 / 待审核，待审核自动全额退款） |
| POST | `/api/orders/{id}/renew` | 申请续租（`days`，生成续租支付单） |
| POST | `/api/orders/{id}/return` | 申请归还（租赁中 → 待归还） |
| POST | `/api/orders/{id}/review` | 发表评价（`rating, content`，每单一次） |
| POST | `/api/payments/{paymentNo}/pay` | 支付（`payType: ALIPAY / WECHAT`，订单/续租通用） |
| GET | `/api/payments/{paymentNo}` | 支付单详情 |
| GET / POST | `/api/service/tickets` | 我的工单 / 创建工单 |
| GET | `/api/service/tickets/{id}` | 工单详情（含对话消息） |
| POST | `/api/service/tickets/{id}/messages` | 用户追加回复 |
| POST | `/api/service/tickets/{id}/close` | 用户关闭工单 |

**管理端（需 ADMIN 角色，`/api/admin/**`）**

| 模块 | 接口 |
| --- | --- |
| 看板 | `GET /api/admin/stats/dashboard?refresh=true` |
| 用户 | `GET /api/admin/users`；`PUT /api/admin/users/{id}/status`；`PUT /api/admin/users/{id}/reset-password` |
| 分类 | `GET/POST /api/admin/categories`；`PUT/DELETE /api/admin/categories/{id}` |
| 电脑 | `GET/POST /api/admin/computers`；`GET/PUT/DELETE /api/admin/computers/{id}`；`PUT /api/admin/computers/{id}/status` |
| 订单 | `GET /api/admin/orders`、`GET /api/admin/orders/{id}`；`POST …/{id}/approve`、`…/{id}/reject`、`…/{id}/settle-return` |
| 支付流水 | `GET /api/admin/payments` |
| 评价 | `GET /api/admin/reviews`；`POST /api/admin/reviews/{id}/reply`；`DELETE /api/admin/reviews/{id}` |
| 维护记录 | `GET/POST /api/admin/maintenances`；`PUT/DELETE /api/admin/maintenances/{id}` |
| 客服工单 | `GET /api/admin/tickets`、`GET /api/admin/tickets/{id}`；`POST …/{id}/messages`、`POST …/{id}/close` |
| FAQ | `GET/POST /api/admin/faqs`；`PUT/DELETE /api/admin/faqs/{id}` |
| 公告 | `GET/POST /api/admin/announcements`；`PUT/DELETE /api/admin/announcements/{id}` |

更详细的业务流程、状态机与表结构说明见 [docs/系统设计说明.md](docs/系统设计说明.md)。

### 订单状态机

```
0 待支付 ──支付成功──▶ 1 待审核 ──管理员通过──▶ 2 租赁中 ──申请归还──▶ 3 待归还 ──验收结算──▶ 4 已完成 ──▶ 可评价
   │                    │                         │  ▲
   │取消 / 30分钟超时    │取消 / 管理员拒绝          │  └──续租支付成功（延长 end_date）
   ▼                    ▼                         ▼
 5 已取消（退款、回补库存） 6 已拒绝（全额退款、回补库存）
```

**归还结算规则**：`逾期天数 = max(0, 实际归还日期 − 应还日期)`；`逾期费 = 日租金 × 1.5 × 逾期天数`；`扣减合计 = 逾期费 + 损坏赔偿`；`应退押金 = max(0, 押金 − 扣减)`；超出押金部分记为 `需补缴金额`。应退押金 > 0 时自动生成退款流水；订单完成、库存 `rented-1 / available+1`。

**净营收口径**：`biz_type ∈ {1,2} 且状态=成功` 的金额之和 − `biz_type = 3（退款）` 的金额之和。

---

## 七、快速开始

### 环境要求

- JDK 8+（本项目在 JDK 8 下开发验证）
- Maven 3.6+（或使用 IntelliJ IDEA 自带的 Maven）
- MySQL 8.0（默认 `root / 123456`，可在 `backend/src/main/resources/application.yml` 修改）
- Redis 5+（默认 `localhost:6379`，无密码）

### 1. 启动 MySQL 并确认账号

默认连接串已带 `createDatabaseIfNotExist=true`，首次启动后端会自动创建 `computer_rental` 库、执行 `schema.sql` 建表，并在用户表为空时写入演示数据（7 个用户、5 个分类、12 款电脑、37 笔不同状态的订单及支付/归还/评价/工单/维护/公告/FAQ 数据）。无需手工导入 SQL。`sql/rental_system.sql` 是同一份干净数据的完整导出（含建库语句、14 张表结构与演示数据），可用于提交存档或手工导入：

```powershell
mysql -uroot -p123456 < sql\rental_system.sql
```

### 2. 启动 Redis

```powershell
redis-server.exe redis.conf          # 任意可用的本地 Redis 均可；默认 127.0.0.1:6379
```

> 本仓库 `.tools/redis/` 下附带了一份已解压的 Windows 版 Redis 5（含 `redis.conf`），可直接运行；`.tools/` 仅为本机演示辅助目录，可忽略。

### 3. 启动后端

```powershell
cd E:\xm2\backend
mvn -DskipTests package
java -jar target\computer-rental-backend.jar
```

若系统未安装 Maven，可使用 IDEA 自带 Maven（本机路径）：

```powershell
$env:JAVA_HOME='E:\java'
& 'E:\IDEA\IntelliJ IDEA 2026.2.0.1\plugins\maven-plugin\lib\maven3\bin\mvn' -f E:\xm2\backend\pom.xml -DskipTests package
```

启动成功后访问 `http://localhost:8080/api/categories` 应返回 JSON。

### 4. 启动前端

```powershell
cd E:\xm2\frontend
npm install        # 首次运行；若本机 npm 缓存目录不可写，可先设置 npm_config_cache
npm run dev        # http://localhost:5173（/api 已代理到 8080）
```

生产构建：`npm run build`，产物位于 `frontend/dist`。

> 本机 npm 默认缓存目录 `E:\web\node.js\node_cache` 不可写，故执行 npm 前可先设置：
> `$env:npm_config_cache='E:\xm2\.tools\npm-cache'`

### 5. 访问系统

| 入口 | 地址 |
| --- | --- |
| 用户端首页 | http://localhost:5173/ |
| 登录 / 注册 | http://localhost:5173/login |
| 管理后台 | http://localhost:5173/admin/dashboard |

### 演示账号

| 角色 | 用户名 | 密码 | 说明 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `admin123` | 林致远，可进入 `/admin/**` 全部后台功能 |
| 普通用户 | `zhangsan` | `123456` | 数码玩家小张，含多笔历史订单 |
| 普通用户 | `lisi` / `wangwu` / `chenchen` / `zhaomin` / `liuyang` | `123456` | 设计师、电竞玩家、研究生、创业者、摄影师等演示用户 |

> 登录页提供演示账号一键填入按钮；仍需输入图形验证码的算术结果（点击图片可刷新）。
> 支付为**模拟支付**：不接入真实第三方渠道，选择支付宝/微信后立即生成成功流水与模拟交易号。

---

## 八、测试

### 端到端接口冒烟测试

确保后端（8080）与 Redis 已启动，然后运行：

```powershell
node scripts/smoke-test.js
```

脚本通过直连 Redis 读取图形验证码答案，覆盖 8 个场景共 **52 项断言**：

1. 认证与验证码：管理员/普通用户验证码登录、错误验证码被拒绝、获取个人资料、普通用户访问管理接口 403
2. 公开查询与缓存：列表分页与价格排序、关键词+分类筛选、详情写入 Redis 缓存、热门排行榜有序、登录用户详情返回收藏状态与评价
3. 管理员数据看板：统计字段完整（30 天趋势/分类分布/热门排行/最新订单）、结果缓存到 Redis
4. 订单全生命周期：取防重令牌 → 创建订单 → Redis/DB 库存同步扣减 → 重复提交与越权查看被拒 → 支付 → 重复支付被拒 → 审核通过（ZSet 热度 +1，租赁中不可取消）→ 续租（生成支付单并顺延租期）→ 申请归还 → 验收结算（扣押金 100、退还其余押金、库存恢复）→ 评价（重复评价被拒）→ 详情含 3 笔支付记录
5. 取消 / 拒绝退款与库存回补
6. 客服工单：创建 → 管理员回复 → 用户追问（状态回到待处理）→ 关闭
7. **并发防超卖**：对剩余库存为 3 的电脑同时发起 10 个下单请求，恰好 3 个成功、7 个被拒，Redis 与数据库库存一致归零；取消测试订单后库存恢复
8. 退出登录：旧令牌立即失效（Redis 白名单已删除）

最近一次运行结果：**通过 52 项，失败 0 项**。

> 冒烟测试会向数据库写入测试订单、退款与工单。如需恢复干净的演示数据：停止后端后删除/重建 `computer_rental` 数据库（并清理 Redis 中 `rental:*` 键），重新启动后端即可自动重新初始化；`DataInitializer` 只在用户表为空时执行。

### 手工验收要点

- 登录页：验证码点击刷新、演示账号一键填入、注册新用户后登录
- 首页：公告弹窗、热门机型通行证、人气榜（Redis ZSet）
- 找电脑：关键词 + 分类 + 品牌 + 价格 + 仅看有货组合筛选，排序与 URL 同步
- 详情页：选日期与天数估算价格、收藏、立即预约
- 确认订单 → 支付页：30 分钟倒计时、选择支付方式、支付成功；待支付订单在「我的订单」可继续支付或取消
- 我的订单：续租、申请归还、评价、查看详情时间线
- 个人中心：修改头像/资料、修改密码后需重新登录
- 服务中心：FAQ 搜索、提交工单、与客服对话
- 管理后台：看板图表与强制刷新；订单审核通过/拒绝/验收结算；电脑上下架与新增；用户禁用/重置密码；客服工单回复；其余管理页增删改查

---

## 九、常见问题

- **启动报数据库连接失败**：确认 MySQL 已启动且 `application.yml` 中账号密码与本地一致。
- **验证码总是提示已过期**：验证码有效期 2 分钟且一次性使用，失败或超时后会自动刷新，重新输入即可。
- **Redis 连不上**：确认 Redis 运行在 6379 端口且无密码；项目未使用 Redis 持久化，重启后缓存与令牌白名单会清空，已登录用户需重新登录（属于白名单机制的正常表现）。
- **端口占用**：后端端口在 `application.yml` 的 `server.port` 修改；前端端口在 `vite.config.js` 修改并同步调整代理目标。
- **演示数据想重置**：见第七节说明，删除数据库后重启后端即可自动重新建表并初始化。
- **生产部署**：执行 `npm run build` 后将 `frontend/dist` 交由 Nginx 托管，并将 `/api` 反向代理到后端 8080；后端 `rental.jwt.secret` 请替换为自定义密钥。

---

## 十、设计说明与声明

- 视觉设计：品牌「极客租 GeekRent」，以硬件规格表与租赁通行证（Rental Pass）为设计语言，深墨底色 + 钴蓝 + 信号黄；数字使用 Space Grotesk，中文使用 Noto Sans SC；支持减少动效偏好与键盘焦点可见。
- 所有电脑插画、图标为项目内自绘 SVG，无外部图片依赖；字体通过 `@fontsource` 本地打包，离线可用。
- 支付、短信、物流均为教学演示所用的模拟实现；系统面向毕业设计展示与课程实践，未做线上支付级别的安全加固。
- 项目主要工作内容对照见 [主要工作内容.md](主要工作内容.md)，详细设计见 [docs/系统设计说明.md](docs/系统设计说明.md)，分工与答辩准备见 [docs/五人分工与答辩指南.md](docs/五人分工与答辩指南.md)，代码串讲讲稿见 [docs/代码讲解稿.md](docs/代码讲解稿.md)。
- 代码中关键实现处保留了中文注释（并发控制、缓存一致性、状态流转、结算公式等），讲解时在编辑器中按类名打开文件、按行号定位，或全局搜索 `防超卖`、`条件更新`、`Cache-Aside` 等关键词即可。
