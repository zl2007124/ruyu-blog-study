# Ruyu-Blog 学习骨架（空框架）

## GitHub 学习仓库说明

本项目基于 [Ruyu-Blog](https://github.com/kuailemao/Ruyu-Blog) 的源码进行学习与复现，保留 Apache-2.0 许可。它是个人学习项目，尚未完成全部业务、登录和权限功能，不作为可直接上线的完整系统。

### 在另一台电脑运行

1. 使用 JDK 17，导入 `blog-backend/pom.xml`。
2. 将 `blog-backend/src/main/resources/application-dev.example.yml` 复制为同目录的 `application-dev.yml`，填写自己的数据库等连接信息。真实开发配置已被 Git 忽略，请勿强行提交密码或密钥。
3. 准备 MySQL 等所需环境。`sql/blog_core.sql` 是初始化脚本，含删表语句，只在专用空学习库中使用，不能直接覆盖已有数据。
4. 启动 `BlogBackendApplication`。当前已实现分类查询和新增相关练习，其余功能参考源码中的 TODO。

### 每次学习后提交

在本仓库目录执行：

```bash
git status
git add .
git diff --cached
git commit -m "描述今天完成的功能"
git push
```

提交前查看差异，确认没有密码、令牌或无关文件。原始项目、教学改写副本和个人技能不包含在此仓库。

## 当前已完成：分类列表查询

- 请求：`GET /category/list`，返回统一的 `code`、`msg`、`data`。
- `CategoryController` 接收请求，调用 `CategoryService`。
- `CategoryServiceImpl` 先查分类，再用普通 `for` 循环逐个创建 `CategoryVO`，复制编号、名称和两个时间字段。
- 每次用当前分类编号设置 `category_id = 当前编号` 的查询条件，调用 `ArticleMapper.selectCount` 取得数量，再调用 `setArticleCount` 填入 VO。
- 把每个 VO 加入结果列表，循环结束后返回只读列表。没有分类时返回空列表，没有文章的分类数量为 0。
- 分类和文章已配置 `@TableLogic`，排除逻辑删除记录。当前数量包括公开、私密和草稿中的未删除文章，与所复现方法的统计范围一致。
- 当前安全配置只放行分类只读接口和接口文档，其余接口暂时拒绝访问；完整 JWT、登录和 RBAC 仍留待后续实现。

启动：使用 JDK 17，运行 `blog-backend` 中的 `BlogBackendApplication`，确保本地数据库配置正确。默认端口仍为 8088，与其他博客副本同时启动时会冲突。

这条业务目前使用“一次分类查询 + 每个分类一次数量查询”的直白写法，便于学习。分类数量较多时，可以再学习分组统计优化。

---

这是从 `Ruyu-Blog-1.7.0` 剥离出来的**空代码框架**，用于你自己动手实现核心功能，配合《Ruyu-Blog 20 天啃透课程》使用。

- **框架层已写好**（能编译、直接使用）：工程配置、实体类、统一响应、异常处理、Redis/MyBatis-Plus/跨域配置、注解定义。
- **核心功能留空 + TODO**（需要你实现）：JWT、Security、RBAC、Redis 缓存、RabbitMQ、AOP、MinIO、Quartz。

> 原项目在 `E:\java_project\Ruyu-Blog-1.7.0`，本骨架在 `E:\java_project\Ruyu-Blog-skeleton`，两者互不影响。实现卡壳时回原项目看对应文件参考。

---

## 目录结构

```
Ruyu-Blog-skeleton/
├── sql/
│   └── blog_core.sql              # 核心建表脚本（10张表 + 种子数据）
└── blog-backend/
    ├── pom.xml                    # 完整依赖（已配好，无需改动）
    └── src/main/
        ├── resources/
        │   ├── application.yml
        │   └── application-dev.yml # 改这里：数据库/Redis/RabbitMQ/MinIO 连接
        └── java/xyz/kuailemao/
            ├── BlogBackendApplication.java   # 启动类 ✅
            ├── domain/                       # 实体 ✅ + LoginUser（TODO）
            ├── domain/response/ResponseResult.java  # 统一响应 ✅
            ├── enums/RespEnum.java           # 状态码 ✅
            ├── exceptions/BusinessException.java   # 业务异常 ✅
            ├── handler/GlobalExceptionControllerHandler.java # 全局异常 ✅
            ├── annotation/                   # 注解 ✅（AccessLimit、LogAnnotation）
            ├── aop/LogAspect.java            # 切面 TODO
            ├── config/                       # Security TODO，其余 ✅
            ├── filter/JwtAuthorizeFilter.java   # JWT过滤器 TODO
            ├── interceptor/AccessLimitInterceptor.java # 限流 TODO
            ├── utils/                        # JwtUtils/RedisCache/SecurityUtils TODO
            ├── mapper/                       # Mapper 基础继承 ✅ + 自定义SQL TODO
            ├── service/ + impl/              # 业务逻辑 TODO
            └── controller/                   # 接口 TODO
```

✅ = 已提供，直接使用；TODO = 需要你实现。

---

## 快速开始

### 1. 环境准备
JDK 17（IntelliJ 选 `ms-17.0.20.1`）、MySQL 8.0、Redis、RabbitMQ（MinIO 到 Day 14 再装）。

### 2. 导入数据库
用 Navicat/DBeaver 执行 `sql/blog_core.sql`。

### 3. 配置
打开 `blog-backend/src/main/resources/application-dev.yml`，填：
- MySQL 账号密码
- Redis 地址（如无密码留空）
- RabbitMQ 账号密码
- JWT 密钥 `jwt.key`（随便填一串）

### 4. 启动
```powershell
cd Ruyu-Blog-skeleton/blog-backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
启动后访问 `http://localhost:8088`。

---

## 实现顺序（对应 20 天课程）

| 顺序 | 文件 | 对应课程 | 实现什么 |
|---|---|---|---|
| 1 | `utils/JwtUtils.java` | Day 6 | 生成/解析 JWT |
| 2 | `filter/JwtAuthorizeFilter.java` | Day 6 | 从请求头取 token 校验 |
| 3 | `config/SecurityConfiguration.java` | Day 7 | 放行规则 + 过滤链 |
| 4 | `domain/LoginUser.java` | Day 7 | UserDetails 实现 |
| 5 | `service/impl/UserServiceImpl.java` | Day 6~8 | 登录/注册 |
| 6 | `mapper/UserMapper.java` 等 | Day 8 | RBAC 多表查询 |
| 7 | `utils/SecurityUtils.java` | Day 7 | 获取当前登录用户 |
| 8 | `service/impl/ArticleServiceImpl.java` | Day 3 | 分页 CRUD |
| 9 | `utils/RedisCache.java` + 文章缓存 | Day 10~11 | Redis 封装 + 缓存 |
| 10 | `service/impl/CommentServiceImpl.java` | Day 12 | 评论 + MQ |
| 11 | RabbitMQ 配置 + 监听器（自己新建） | Day 12 | 异步邮件 |
| 12 | `interceptor/AccessLimitInterceptor.java` | Day 13 | 限流 |
| 13 | `aop/LogAspect.java` | Day 13 | 操作日志 |
| 14 | MinIO 配置 + 上传接口（自己新建） | Day 14 | 文件上传 |
| 15 | Quartz 任务（自己新建） | Day 15 | 定时任务 |

---

## 已提供 vs 需实现（一句话区分）

- **已提供**（框架层，别浪费时间重写）：`pom.xml`、配置文件、实体类、`ResponseResult`、`RespEnum`、`BusinessException`、全局异常、`RedisConfig`、`MybatisPlusConfig`、`WebConfig`、`AccessLimit`/`LogAnnotation` 注解、Mapper 的 `BaseMapper` 继承。
- **需实现**（学习重点，面试考点）：JWT 工具 + 过滤器、Security 配置、RBAC 查询逻辑、登录/注册业务、文章缓存、RabbitMQ 异步、AOP 限流/日志、MinIO 上传、Quartz。

---

## 建议

1. 别急着一次写完，按上表顺序一天一块。
2. 每个 TODO 文件里都写了"学习点"和"实现思路"，先读注释再动手。
3. 卡住了回原项目 `Ruyu-Blog-1.7.0` 找同名文件看参考，但**看懂后自己重写**，不要直接复制。
4. 每实现完一个功能，跑起来用 `http://localhost:8088/doc.html`（knife4j）或 curl 验证。
