本项目基于 [Ruyu-Blog](https://github.com/kuailemao/Ruyu-Blog) 的源码进行学习与复现，保留 Apache-2.0 许可。仅供个人学习用项目

## 已有核心业务

分类基础CRUD、文章分页/详情/发布/修改/逻辑删除与标签关联、BCrypt登录、JWT和数据库RBAC、Redis详情缓存与限流、顶级评论和RabbitMQ邮件通知、MinIO图片上传与文章封面、Redis浏览量与Quartz定时同步。文章列表已使用请求内Map复用分类查询结果。

这是部分复现，不能当成原版全量功能或已完成原前端联调。测试范围和个人课程安排以个人学习记录为准。

## 2026-12-09补齐的重复业务

| 功能 | 接口 | 访问要求 |
|---|---|---|
| 标签及公开文章数量 | GET /tag/list | 匿名 |
| 后台标签列表 | GET /tag/back/list | blog:tag:list |
| 标签名称/创建时间搜索 | POST /tag/back/search | blog:tag:search |
| 标签详情 | GET /tag/back/get/{id} | blog:tag:search |
| 新增标签 | PUT /tag/back/add，也支持PUT /tag | blog:tag:add |
| 修改标签 | POST /tag/back/update | blog:tag:update |
| 批量逻辑删除标签 | DELETE /tag/back/delete | blog:tag:delete |
| 热门文章 | GET /article/hot?limit=5 | 匿名 |
| 置顶推荐 | GET /article/recommend?limit=5 | 匿名 |
| 随机文章 | GET /article/random?limit=5 | 匿名 |
| 同分类相关文章 | GET /article/related/{categoryId}/{articleId}?limit=5 | 匿名 |
| 分页归档 | GET /article/archive?page=1&pageSize=10&year=2026&month=11 | 匿名 |

新增标签请求示例：`{"tagName":"Spring Boot"}`；修改时增加`id`；删除请求体为`[1,2]`。搜索示例：`{"tagName":"Java","startTime":"2026-01-01 00:00:00","endTime":"2026-12-31 23:59:59"}`，搜索条件可以省略。

标签名会去掉首尾空格并检查重名；仍有关联文章的标签禁止删除，批量删除在事务内执行。公共标签文章数只统计未删除且公开的文章。重名检查目前是应用层检查，尚未添加数据库唯一约束；并发新增重名仍是待处理边界。

辅助文章列表仅返回公开、未删除的文章，使用骨架现有ArticleListVO；只是查询，不增加浏览量。limit范围1至20，归档pageSize范围1至100，月份必须配合年份。热门排名按数据库中已同步的浏览量，展示数量优先使用Redis，因此排名可能落后一个同步周期。随机查询适合当前小型博客，大表应改为采样。

这些响应结构没有承诺与原前端完全兼容。分页归档是骨架的新接口，未直接复制原版一次返回全部正文的时间轴。推荐仅表示置顶推荐，不是个性化推荐算法。

分类后台单条查询已要求`blog:category:search`，新增/修改/删除分别要求`blog:category:add/update/delete`。此前匿名测试这些路径的请求现在会被拒绝。未自动为testuser或其他真实账号增加权限；需给测试账号分配对应角色权限后调用。

## 尚未完成的主要业务

| 工作组 | 具体缺口 |
|---|---|
| 账号完整流程 | 注册、邮箱验证/重置密码、当前用户信息与资料头像、退出后凭证失效 |
| 文章编辑和后台 | 编辑分类与标签关联、后台列表/编辑回显、独立置顶和状态管理、按标签查询与文章搜索补全 |
| 评论完整流程 | 回复关系与分页、后台审核/删除、被回复者通知、不可见文章及越权边界 |
| 点赞和收藏 | 点赞/取消/状态、收藏/取消/列表、重复请求及并发约束、已下架文章处理 |
| 权限管理接口 | 用户角色分配、角色权限分配、角色启停与查询、后台菜单/路由；当前只有鉴权读取链路 |
| 日志与排查 | 操作日志、登录日志、敏感字段脱敏、后台查询和请求追踪 |
| 可靠性补齐 | MQ重复消费与投递失败补偿、缓存并发/失效问题、浏览量故障恢复、关键边界测试 |
| 联调与交付 | 骨架和前端API对齐、CORS/鉴权错误处理、完整业务回归、环境配置和部署文档 |

可选附属业务：友情链接、留言板、树洞、轮播图、相册、网站/站长配置、第三方OAuth、IP黑名单和服务器监控。求职版可先跳过；其中普通CRUD后续可以由辅助工具实现，不代表本次已经补上。

## 检查方式

单元与权限测试：`mvn -Dtest=ManagementSecurityTest,FileServiceImplTest,JwtUtilsTest test`。

真实MySQL回滚验收需先配置本地application-dev.yml，并设置环境变量`BLOG_DB_TESTS=true`，然后运行`mvn -Dtest=SupplementaryBusinessIntegrationTest test`。此测试关闭Quartz及MQ消费，测试新增的标签/文章/关联随事务回滚；自增序列可能留下空号。未配置此开关时跳过真实数据库测试。

不要将本地数据库密码、JWT密钥、SMTP授权码或MinIO密钥提交到Git。

