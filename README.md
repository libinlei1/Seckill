# 物联网抢答器管理系统

## 项目简介

这是一个基于Spring Boot的物联网抢答器管理系统，支持通过MQTT协议接收设备抢答请求，使用Redis进行高并发处理，确保抢答的公平性和实时性。

## 功能特性

- 🎯 **抢答活动管理**: 创建和管理抢答活动
- 📱 **设备抢答**: 支持多个设备同时抢答
- ⚡ **高并发处理**: 使用Redis + Lua脚本保证原子性
- 📊 **实时结果**: 实时查看抢答结果和排名
- 🔄 **数据同步**: Redis和数据库数据一致性保障
- 📡 **MQTT通信**: 支持物联网设备通信

## 技术栈

- **后端**: Spring Boot 3.0.2, Java 17
- **数据库**: MySQL + MyBatis Plus
- **缓存**: Redis
- **消息队列**: MQTT (Spring Integration)
- **前端**: HTML5 + CSS3 + JavaScript

## 快速开始

### 1. 环境准备

确保你的系统已安装：
- Java 17+
- MySQL 8.0+
- Redis 6.0+
- MQTT Broker (如 Mosquitto)

### 2. 配置修改

修改 `src/main/resources/application.yml`:

```yaml
spring:
  mybatis:
    mapper-locations: classpath:mappers/*xml
    type-aliases-package: com.lbl.seckill.mybatis.entity
  server:
    port: 8080

redis:
  host: localhost
  port: 6379
  database: 8

mqtt:
  url: tcp://127.0.0.1:1883
  username: admin
  password: public
  client:
    id: boot-app
```

### 3. 启动应用

```bash
# 编译项目
mvn clean compile

# 启动应用
mvn spring-boot:run
```

### 4. 使用前端页面

打开浏览器访问：
- **管理页面**: `answer-management.html`
- **测试页面**: `test-answer-system.html`

## API接口

### 设置抢答活动

```http
POST /seckill/set
Content-Type: application/json

{
    "answerId": 1,
    "answerPassword": 12345,
    "amount": 10
}
```

### 查询抢答结果

```http
GET /seckill/getResult?seckillPassword=12345
```

## MQTT主题

系统订阅以下MQTT主题：
- `seckill/device/+/request` - 设备抢答请求
- `seckill/admin/+/command` - 管理员命令

### 设备抢答消息格式

```json
{
    "deviceId": 1001,
    "answerPassword": 12345,
    "timestamp": 1698765432000
}
```

## 系统架构

```
┌─────────────────┐    MQTT    ┌─────────────────┐
│   物联网设备     │ ──────────► │   MQTT Broker   │
└─────────────────┘            └─────────────────┘
                                        │
                                        ▼
┌─────────────────┐            ┌─────────────────┐
│   前端管理页面   │ ◄───────── │  Spring Boot    │
└─────────────────┘   HTTP     │    应用服务器    │
                               └─────────────────┘
                                        │
                                        ▼
                               ┌─────────────────┐
                               │      Redis      │
                               │   (缓存+队列)   │
                               └─────────────────┘
                                        │
                                        ▼
                               ┌─────────────────┐
                               │     MySQL       │
                               │   (数据持久化)   │
                               └─────────────────┘
```

## 核心流程

### 1. 抢答活动设置
1. 管理员通过前端页面设置抢答活动
2. 系统将活动信息保存到数据库
3. 同时将库存信息写入Redis

### 2. 设备抢答流程
1. 设备通过MQTT发送抢答消息
2. 系统接收消息并解析
3. 执行Lua脚本进行原子性抢答处理
4. 成功抢答的设备信息记录到Redis
5. 返回抢答结果

### 3. 结果查询
1. 管理员查询抢答结果
2. 系统从Redis获取成功抢答的设备列表
3. 按时间戳排序返回结果

## 数据模型

### Answer (抢答活动)
```java
public class Answer {
    private int answerId;        // 抢答活动ID
    private int answerPassword;  // 抢答密码
    private int amount;          // 抢答名额
}
```

### AnswerMessage (抢答消息)
```java
public class AnswerMessage {
    private int deviceId;        // 设备ID
    private int answerPassword;  // 抢答密码
    private Long timestamp;      // 时间戳
}
```

## Redis键设计

- `seckill:amount:{password}` - 抢答库存
- `seckill:order:{password}` - 已抢答设备集合
- `seckill:success:{password}` - 成功抢答结果(有序集合)

## Lua脚本说明

`seckill.lua` 脚本确保抢答操作的原子性：

1. 检查库存是否存在
2. 检查库存是否充足
3. 检查设备是否已抢答
4. 原子性减库存和记录订单

## 部署建议

### 生产环境配置

1. **Redis集群**: 使用Redis Cluster提高可用性
2. **MQTT集群**: 使用MQTT集群处理大量设备连接
3. **负载均衡**: 使用Nginx进行负载均衡
4. **监控告警**: 集成监控系统监控系统状态

### 性能优化

1. **连接池**: 配置Redis和数据库连接池
2. **缓存预热**: 启动时预热热点数据
3. **限流**: 实现接口限流防止恶意请求
4. **异步处理**: 使用消息队列异步处理非关键操作

## 故障排查

### 常见问题

1. **MQTT连接失败**
   - 检查MQTT Broker是否启动
   - 验证用户名密码配置
   - 检查网络连接

2. **Redis连接失败**
   - 检查Redis服务状态
   - 验证连接配置
   - 检查防火墙设置

3. **抢答结果不一致**
   - 检查Lua脚本执行
   - 验证Redis数据
   - 查看应用日志

### 日志查看

```bash
# 查看应用日志
tail -f logs/application.log

# 查看错误日志
grep ERROR logs/application.log
```

## 贡献指南

1. Fork 项目
2. 创建功能分支
3. 提交更改
4. 推送到分支
5. 创建 Pull Request

## 许可证

MIT License

## 联系方式

如有问题或建议，请联系开发团队。
