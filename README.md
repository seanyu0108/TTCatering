# 扫码点餐系统

一个面向店内桌码点餐的前后端分离项目。前端使用 uni-app 同时构建微信小程序和 H5，后端使用 Java 21 + Spring Boot，数据库使用 PostgreSQL。当前使用 Docker Compose 部署，暂不启用 Kubernetes。

当前代码完成了菜单展示、桌号进入、购物车、服务端计价下单、订单详情、历史订单、管理员登录、菜品管理、图片上传和优惠券领取/核销流程。数据库由 Flyway 自动建表并写入演示数据。

## 技术栈

| 模块 | 技术 |
|---|---|
| 小程序与 H5 | uni-app、Vue 3、TypeScript、Pinia、Vite |
| 后端 | Java 21、Spring Boot 3.5、Spring MVC、JdbcClient |
| 数据库 | PostgreSQL 16、Flyway |
| 容器与部署 | Docker Compose |
| 图片存储 | 固定演示图随前端构建，管理员上传图持久化到根目录 `img/` |
| 持续集成 | GitHub Actions |

## 项目结构

```text
.
├─ frontend/                  # uni-app 前端
│  └─ src/
│     ├─ api/                 # 后端接口封装
│     ├─ pages/               # 首页、菜单、结算、订单
│     ├─ stores/              # Pinia 购物车状态
│     └─ types/               # 接口类型
├─ backend/                   # Spring Boot 后端
│  └─ src/main/
│     ├─ java/com/zaobian/order/
│     └─ resources/db/migration/
├─ deploy/k8s/
│  ├─ base/                   # 公共 Kubernetes 工作负载
│  └─ overlays/
│     ├─ test/                # 测试环境
│     └─ prod/                # 生产环境
└─ .github/workflows/         # CI 与手动部署
```

## 本地开发

### 1. 准备 PostgreSQL

本地统一连接 VMware 虚拟机中的业务数据库：

| 数据库 | 用户名 | 地址 |
|---|---|---|
| `ttcatering` | `manage` | `192.168.165.129:5432` |

本地凭据保存在已被 Git 忽略的 `backend/.env.local` 中。其他开发者可从
`backend/.env.local.example` 创建自己的本地配置。管理面和用户面共享这个
数据库，通过应用接口和管理员权限隔离访问范围。

项目自带的本地容器也使用同一个数据库名称和账号。如果改用它，需要设置
`POSTGRES_PASSWORD`，并将 `backend/.env.local` 中的数据库地址改为 `localhost`：

```bash
docker compose -f deploy/local/compose.yaml up -d postgres
```

### 2. 启动后端

需要 JDK 21 和 Maven 3.9+：

```bash
cd backend
mvn spring-boot:run
```

默认激活 `test` profile 并连接统一业务数据库，访问
`http://localhost:8080/actuator/health` 检查服务状态。Flyway 会自动创建表和演示菜单。

管理端接口位于 `/api/v1/admin/**`，使用管理员令牌保护。首次启动会创建
`admin / admin123` 演示账号，生产部署必须通过环境变量修改密码和令牌密钥。

主要接口：

```text
GET  /api/v1/menu
GET  /api/v1/coupons
POST /api/v1/coupons/{id}/claim
POST /api/v1/orders
GET  /api/v1/orders/{orderNo}
GET  /api/v1/orders?tableNo=A08
POST /api/v1/admin/auth/login
GET  /api/v1/admin/menu
PATCH /api/v1/admin/menu/items/{id}
POST /api/v1/admin/menu/items/{id}/image
GET  /api/v1/admin/coupons
POST /api/v1/admin/coupons
```

下单接口要求请求头 `Idempotency-Key`，服务端以数据库唯一约束防止重复订单。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev:mp-weixin
```

微信开发者工具导入 `frontend/dist/dev/mp-weixin`。H5 使用 `npm run dev:h5`。

小程序测试和发布前，需要把 `frontend/src/manifest.json` 中的 `mp-weixin.appid` 改成真实 AppID，并把 `.env.test`、`.env.production` 中的 API 地址替换为已经配置到微信后台的合法 HTTPS 域名。

## Docker 部署

先创建本地环境变量文件，并修改其中的数据库密码、管理员密码和令牌密钥：

```bash
cp deploy/local/.env.example deploy/local/.env
```

构建并启动 PostgreSQL、API 和 H5：

```bash
docker compose --env-file deploy/local/.env -f deploy/local/compose.yaml up -d --build
```

启动后访问：

- H5 用户端：`http://localhost:8081`
- 管理端：`http://localhost:8081/#/pages/admin/login/index`
- API 健康检查：`http://localhost:8080/actuator/health`

如果 `8080` 或 `8081` 已被占用，可通过 `API_PORT`、`WEB_PORT` 修改宿主机端口，
并同步修改 `VITE_API_BASE_URL` 与 `CORS_ALLOWED_ORIGINS`。

根目录 `img/` 会绑定挂载到 API 容器的 `/app/img`。管理员上传的图片写入
`img/menu/`，重新部署容器不会删除。Linux 宿主机需要确保该目录可由容器
UID/GID `10001:10001` 写入：

```bash
sudo chown -R 10001:10001 img
```

固定演示菜品图位于 `frontend/src/static/menu/`，会随小程序和 H5 构建产物发布。
可编辑的 SVG/PNG 源文件放在 `frontend/design/menu/`，不会进入小程序包。
修改 `VITE_API_BASE_URL` 和 `CORS_ALLOWED_ORIGINS` 后需要重新构建 Web 容器。

`.github/workflows/ci.yml` 会在提交和 PR 时执行前端类型检查、双端构建和后端测试。
原 `deploy/k8s/` 与 Docker 镜像发布工作流暂时保留，当前不作为部署入口。

## 上线前仍需完成

- 接入门店/桌台实体和多门店权限，当前桌号仅作为订单字段。
- 接入微信登录与微信支付 v3，处理支付回调验签、幂等和退款。
- 增加后厨叫号、打印小票和库存管理。
- 根据真实支付和点餐压力补充数据库索引、限流和可观测性告警。
- 为 Docker 部署接入日志、监控、`img/` 与 PostgreSQL 定期备份。

