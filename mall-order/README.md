# MallOrder - 高并发电商订单系统

## 📌 项目简介

MallOrder 是一个基于 **Spring Boot 3 + Redis + RabbitMQ** 的高并发电商订单系统，涵盖商品管理、购物车、订单流程、秒杀抢购、支付等核心电商链路，重点解决高并发场景下的 **库存超卖、订单重复提交、接口限流** 等问题。

## 🏗 技术架构

| 技术 | 说明 |
|------|------|
| **Spring Boot 3.2** | 基础框架 |
| **Spring Security + JWT** | 认证授权，双Token机制（Access + Refresh） |
| **MyBatis-Plus** | ORM框架，分页插件 + 乐观锁插件 |
| **MySQL 8.0** | 主数据库 |
| **Redis** | 缓存、购物车、库存预减、限流、分布式会话 |
| **Redisson** | 分布式锁（秒杀场景） |
| **RabbitMQ** | 消息队列：异步下单、延迟关单、库存回滚 |
| **Druid** | 数据库连接池 |
| **Knife4j** | 接口文档（Swagger增强） |
| **Hutool** | Java工具类库 |
| **Lombok** | 简化代码 |

## 🎯 核心功能模块

### 1. 用户模块
- 注册/登录（BCrypt加密）
- JWT双Token认证（AccessToken 2h + RefreshToken 7d）
- Token刷新、主动失效
- RBAC权限控制

### 2. 商品模块
- 商品分页查询（分类/关键词搜索）
- 商品详情缓存（Redis，随机过期防雪崩）
- 商品库存实时查询

### 3. 购物车模块
- 基于 Redis Hash 实现
- 添加/修改/删除/清空
- 自动计算小计、总价
- 库存状态校验

### 4. 订单模块（核心）
- **幂等性**：基于Token的防重复提交
- **下单流程**：
  1. 幂等校验
  2. 验证商品状态
  3. Redis预减库存（Lua脚本原子操作）
  4. 雪花算法生成订单号
  5. 创建订单 + 订单项（事务）
  6. 数据库乐观锁扣减库存
  7. MQ发送延迟消息（超时30分钟自动关单）
- **取消订单**：状态校验 → 更新状态 → Redis+DB库存回滚
- **超时自动关单**：RabbitMQ死信队列实现延迟消息

### 5. 秒杀模块（高并发核心）
- **三重防超卖机制**：
  - 第一层：Redis Lua脚本原子预减库存
  - 第二层：Redisson分布式锁串行化
  - 第三层：数据库乐观锁（version字段）
- **接口限流**：滑动窗口限流（Redis Lua脚本）
- **防重复秒杀**：Redis标记已参与用户
- **库存预热**：活动开始前将库存加载到Redis

### 6. 支付模块
- 创建支付单
- 模拟支付回调（真实项目对接支付宝/微信SDK）
- 支付状态查询
- 支付成功自动更新订单状态

### 7. 运维功能
- **AOP操作日志**：自定义注解 `@OperLog`，异步记录
- **接口限流**：自定义注解 `@RateLimit`，Redis Lua脚本实现
- **全局异常处理**：统一响应格式
- **分页封装**：通用 `PageResult`

## 📁 项目结构

```
mall-order/
├── sql/                          # SQL脚本
│   └── init.sql                  # 数据库初始化
├── src/main/java/com/mall/order/
│   ├── MallOrderApplication.java # 启动类
│   ├── annotation/               # 自定义注解
│   │   ├── OperLog.java          # 操作日志注解
│   │   └── RateLimit.java        # 限流注解
│   ├── aspect/                   # AOP切面
│   │   ├── OperationLogAspect.java  # 操作日志切面
│   │   └── RateLimitAspect.java     # 限流切面
│   ├── common/                   # 通用类
│   │   ├── Constants.java        # 系统常量
│   │   ├── PageResult.java       # 分页结果
│   │   ├── Result.java           # 统一响应
│   │   └── ResultCode.java       # 状态码枚举
│   ├── config/                   # 配置类
│   │   ├── MyBatisPlusConfig.java   # MyBatis-Plus (分页+乐观锁+自动填充)
│   │   ├── RabbitMQConfig.java      # RabbitMQ (延迟队列+死信)
│   │   ├── RedisConfig.java         # Redis (序列化+Lua脚本)
│   │   ├── SecurityConfig.java      # Spring Security
│   │   └── ThreadPoolConfig.java    # 线程池
│   ├── controller/               # 控制层
│   │   ├── CartController.java
│   │   ├── OrderController.java
│   │   ├── PaymentController.java
│   │   ├── ProductController.java
│   │   ├── SeckillController.java
│   │   └── UserController.java
│   ├── dto/                      # 请求DTO
│   ├── entity/                   # 实体类
│   ├── enums/                    # 枚举
│   ├── exception/                # 异常处理
│   ├── mapper/                   # 持久层
│   ├── mq/                       # MQ消费者
│   ├── security/                 # 安全模块
│   ├── service/                  # 业务层
│   │   └── impl/                 # 业务实现
│   ├── util/                     # 工具类
│   │   ├── RedisUtil.java        # Redis工具
│   │   ├── SnowflakeIdGenerator.java  # 雪花算法ID
│   │   └── UserContext.java      # 用户上下文
│   └── vo/                       # 响应VO
├── src/main/resources/
│   └── application.yml           # 配置文件
└── pom.xml                       # Maven依赖
```

## 🔧 环境要求

- JDK 17+
- MySQL 8.0+
- Redis 6.0+
- RabbitMQ 3.12+
- Maven 3.8+

## 🚀 快速开始

### 1. 初始化数据库
```sql
-- 执行 sql/init.sql
mysql -u root -p < sql/init.sql
```

### 2. 修改配置
编辑 `src/main/resources/application.yml`，修改数据库、Redis、RabbitMQ 连接信息。

### 3. 启动项目
```bash
mvn spring-boot:run
```

### 4. 访问接口文档
```
http://localhost:8080/api/doc.html
```

### 5. 测试账号
| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | admin123 |
| 测试用户 | testuser | 123456 |

## 📊 接口列表

| 模块 | 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|------|
| 用户 | POST | /user/register | 注册 | × |
| 用户 | POST | /user/login | 登录 | × |
| 用户 | POST | /user/refresh-token | 刷新Token | × |
| 用户 | GET | /user/info | 获取用户信息 | ✓ |
| 商品 | GET | /product/list | 商品列表 | × |
| 商品 | GET | /product/detail/{id} | 商品详情 | × |
| 商品 | GET | /product/stock/{id} | 库存查询 | ✓ |
| 购物车 | POST | /cart/add | 添加购物车 | ✓ |
| 购物车 | GET | /cart | 查看购物车 | ✓ |
| 购物车 | PUT | /cart/update | 更新数量 | ✓ |
| 购物车 | DELETE | /cart/remove/{id} | 删除商品 | ✓ |
| 订单 | GET | /order/idempotent-token | 获取幂等Token | ✓ |
| 订单 | POST | /order/create | 创建订单 | ✓ |
| 订单 | GET | /order/detail/{orderNo} | 订单详情 | ✓ |
| 订单 | GET | /order/my-orders | 我的订单 | ✓ |
| 订单 | POST | /order/cancel/{orderNo} | 取消订单 | ✓ |
| 秒杀 | GET | /seckill/list | 秒杀活动列表 | × |
| 秒杀 | POST | /seckill/do | 执行秒杀 | ✓ |
| 秒杀 | POST | /seckill/warmup/{id} | 库存预热 | ✓ |
| 支付 | POST | /payment/create | 创建支付单 | ✓ |
| 支付 | POST | /payment/callback | 支付回调 | × |
| 支付 | GET | /payment/status/{orderNo} | 支付状态 | ✓ |

## 🔑 核心技术亮点

### 1. 库存防超卖（三重保障）
```
请求 → Redis Lua原子预减 → Redisson分布式锁 → DB乐观锁 → 成功
         ↓ 库存不足           ↓ 获取锁失败        ↓ version冲突
       直接返回失败          返回繁忙              回滚Redis库存
```

### 2. 订单超时自动关闭
```
下单成功 → 发送消息到延迟队列(TTL 30min)
              ↓ 超时
         死信交换机 → 取消队列 → 消费者检查订单状态
                                    ↓ 仍为待支付
                              更新状态 + 回滚库存
```

### 3. Redis Lua脚本保证原子性
- **库存扣减**：`GET + 判断 + DECRBY` 原子执行
- **接口限流**：滑动窗口计数器原子执行

### 4. 幂等性设计
- 下单前获取Token → Token存Redis → 下单时删除Token（原子操作）
- Token已消费则拒绝重复提交

## 📝 License

MIT License
