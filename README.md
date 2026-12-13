# 交易订单管理平台

这是一个使用 Java、MySQL 和 MongoDB 实现的个人数据库课程项目，主要用于练习关系型与文档型数据库的协同设计、DAO 分层、JDBC 事务和数据统计。

> 项目当前是本地桌面演示系统，不接入真实支付渠道，也不应直接用于生产环境。

## 先看一次下单

[订单 DAO](src/main/java/com/paymentsystem/dao/mysql/OrderDAO.java) 在同一条 JDBC 连接上执行两步操作。

1. 用商品主键和 `status = 'AVAILABLE'` 作为更新条件。只有受影响行数为 1 的请求才能继续。
2. 用 `INSERT ... SELECT` 读取商品价格，写入待支付订单。写入失败则回滚，商品恢复可售。

[订单集成测试](src/test/java/com/paymentsystem/dao/mysql/OrderDAOTest.java) 可以独立运行。只需准备空的 MySQL 8 测试实例，执行 `src/main/resources/sql/table.sql`，按下文第 3 步配置连接，再执行 `mvn "-Dtest=OrderDAOTest" test`。无需 MongoDB 和示例数据。

| 测试场景 | 核验结果 |
| --- | --- |
| 调用方传入 0.01 元 | 订单按商品表中的 199.00 元落库 |
| 两个线程同时购买 | 仅一次成功，数据库中只有一笔订单 |
| 非法用户导致外键检查失败 | 无残留订单，商品可再次下单 |
| 同一商品再次提交 | 第二次返回失败，订单数不变 |

## 技术栈

- Java 17、Maven、Swing
- MySQL 8、JDBC、HikariCP
- MongoDB Java Driver
- BCrypt、SLF4J/Logback、JUnit 5

## 功能与数据划分

- MySQL：用户、分类、商品与订单等结构化业务数据
- MongoDB：商品详情、评论、行为日志与系统日志
- Service：用户、交易、推荐与统计业务
- DAO：封装 MySQL 和 MongoDB 的数据访问逻辑
- SQL 脚本：表、测试数据、视图、存储过程与触发器

```text
Swing / Main
      │
   Service
   ┌──┴───────────┐
MySQL DAO      MongoDB DAO
   │               │
MySQL 8          MongoDB
```

## 本地运行

### 1. 准备环境

- JDK 17+
- Maven 3.8+
- MySQL 8+
- MongoDB 5+

### 2. 初始化数据库

按需执行 `src/main/resources/sql/` 中的脚本：

1. `table.sql`
2. `trigger.sql`
3. `view.sql`
4. `procedure.sql`
5. `test_data.sql`
6. 使用 Mongo Shell 或 MongoDB Compass 执行 `mongo_init.js`

### 3. 配置本地连接

复制示例配置：

```powershell
Copy-Item src/main/resources/db.properties.example src/main/resources/db.properties
```

然后只在本地修改 `db.properties`。该文件已被 `.gitignore` 忽略，不应提交数据库密码。

### 4. 构建与测试

```bash
mvn test
```

DAO 测试需要本地 MySQL、MongoDB 服务及初始化数据。程序入口为 `com.paymentsystem.Main`，桌面界面入口为 `com.paymentsystem.gui.SwingApp`。

## 下单与旧数据升级

一条商品记录只能被成功下单一次。下单事务先将 `AVAILABLE` 商品更新为 `RESERVED`，再使用商品表的价格写入 `PENDING` 订单。订单号使用 UUID 并由订单表主键约束。写入失败时，商品状态随事务回滚。

已有数据库升级前，请退出旧版程序，备份数据库，再执行 `src/main/resources/sql/migrate_order_status.sql` 和更新后的 `procedure.sql`。迁移会转换旧状态，并将已有待支付或已支付订单关联的可售商品标记为已占用。历史订单保留。首次建库使用更新后的初始化脚本即可。

初始化测试 MySQL 后，可用 `mvn -Dtest=OrderDAOTest test` 单独验证金额来源、并发下单、重复下单和事务回滚。

## 项目边界

当前实现适合展示数据库设计与 Java 数据访问能力，仍有以下限制：

- 未接入真实支付渠道，不包含支付回调、退款、对账等流程
- 一条商品记录对应一个可售单位，尚未实现取消后释放商品或按请求键返回原订单
- 自动化测试依赖本地数据库，尚未容器化
- Swing 界面仅用于本地功能演示
