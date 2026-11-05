# 星萤经营管理系统 · 后端

适用场景：店铺需要会员储值系统、预约系统、商城系统等。

已验证场景/已接入案例：理发店会员充值、美妆美甲店预约、社区跑腿小程序、大学跑腿小程序、便利店、餐饮店、花店、奶茶店。

系统包含：微信小程序（顾客充值、点单、预约、支付等功能）+电脑管理端（商家在后台查看经营数据、流水、对账、管理员工等），以及一套后端。

本仓库只含后端。完整系统还需要：

| 仓库 | 说明 |
|------|------|
| [xy-control-java](https://github.com/HQian0526/xy-control-java) | 本仓库，Spring Boot 接口 |
| [xy-vben-admin](https://github.com/HQian0526/xy-vben-admin) | PC 管理端（Vue 3） |
| [xy-community-sapp](https://github.com/HQian0526/xy-community-sapp) | 微信小程序（uni-app） |

> 想直接上线、或本地跑不通，可以联系作者帮忙部署：邮箱 **963497073@qq.com**，GitHub [@HQian0526](https://github.com/HQian0526)。

## 能做什么

- 多店铺：超管看全部，商家只看自己的店
- 商品 / 分类、订单、配送费、营业时间
- 会员储值、核销、优惠券、促销
- 客资、黑名单、员工、小票打印机
- 店铺合同：草稿、发起签署、商家手写签名、PC 打印
- 微信登录与微信支付（需自行配置商户号）
- 文件上传（腾讯云 COS）

## 技术栈

- Java 21、Spring Boot 3.4
- MyBatis-Plus、PageHelper
- MySQL、Redis
- JWT 登录
- 微信小程序 / 微信支付
- 腾讯云 COS 存图片和文件

接口根路径：`http://localhost:8080/api`

## 环境

- JDK 21
- Maven 3.8+
- MySQL 8
- Redis

## 本地运行

1. 建库，例如 `autoroom`，字符集 `utf8mb4`。

2. 导入表结构。底稿在 `src/main/resources/sql/autoroom.sql`，之后按时间把同目录里的增量 SQL 补跑一遍（店铺、会员、订单、合同等）。

3. 改 `src/main/resources/application.yml`，请改成你自己的：

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/autoroom?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
    username: root
    password: 你的密码
```

同时填好：

- Redis
- `jwt.secret-key`
- 微信小程序 `app-id` / `app-secret`（没有可先空着，仅调试 PC 登录）
- 微信支付、COS（没有支付和上传时可以后配）

4. 启动：

```bash
mvn spring-boot:run
```

或用 IDE 运行主类 `SpringbootTemplateApplication`。

5. 健康检查：浏览器访问 `http://localhost:8080/api`，再开 PC 端连这个地址。

## 目录（简要）

```
src/main/java/.../
  controller/     接口
  serviceimpl/    业务
  entity/         实体
  mapper/         Mapper
  utils/          JWT、店铺权限等
src/main/resources/
  mapper/         XML
  sql/            建表与增量脚本
  application.yml 配置
```

接口习惯：增 `addXxx`、改 `updateXxx`、查 `findXxx`（分页）、删 `deleteXxx`（逻辑删除，字段 `deleted`）。

## 和前端怎么连

- PC：`xy-vben-admin` 开发代理把 `/api` 转到 `http://localhost:8080/api`
- 小程序：改 `common/api/config.js` 里的 `API_BASE_URL`
- 真机调试不要用 `localhost`，改成电脑局域网 IP

## 部署上线

自己部署需要：Linux 或同类服务器、MySQL、Redis、HTTPS 网关、微信公众平台、COS、（可选）微信支付。证书、密钥、回调地址不要提交到 Git。

**更省事：把需求发到 xingying003@126.com**，说明店铺类型、要不要支付/小程序过审，作者可以按这套代码帮你部署。

## 说明

- 从 Spring Boot 模板改来，包名仍可能是 `com.example.springboottemplate`
- 开源方便学习和对接；商用部署请先联系作者
- 请勿把真实密钥、商户私钥提交进仓库
