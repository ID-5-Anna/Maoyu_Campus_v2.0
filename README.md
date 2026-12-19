# 猫屿学院 | 校园猫咪观察站

一个用于记录和分享校园流浪猫信息的 Web 应用。

## 页面展示

- **首页展示**：展示推荐猫咪和快捷入口
  <img width="3072" height="1728" alt="128383757886793b856f3a04a9f44c7b" src="https://github.com/user-attachments/assets/1f2c1a86-140d-448f-85b7-21ed5a633ccb" />

- **猫咪档案**：查看所有猫咪的详细信息

  <img width="3072" height="1732" alt="2a37804dc018cab76b9d415869e72667" src="https://github.com/user-attachments/assets/f4d413cb-5659-4ced-be0f-0b1b9e94dd83" />

- **猫咪地图**：在地图上查看猫咪的位置

  <img width="3064" height="1722" alt="35105d4fd2d3bc55f3700924732aee4f" src="https://github.com/user-attachments/assets/374b0c2c-785f-45fe-aed6-8ed4babb25a0" />

- **艾维（Avi）界面精灵**：可拖动的界面小猫，点击弹出支持 Markdown 的智能问答窗口；用户消息使用个人资料头像

  <img width="854" height="523" alt="image" src="https://github.com/user-attachments/assets/9afa30af-9004-456b-8cc9-9bd4675c43c1" />
  
- **登录欢迎卡片**：每次成功登录后弹出艾维（Avi）欢迎卡片，并实时生成一句不重复的 AI 问候语

  <img width="3068" height="1736" alt="0ecbf306f1583a50b06645c0dd11eaa4" src="https://github.com/user-attachments/assets/deb6487c-1f22-4aa3-8afe-247ecb222414" />

- **照片墙**：上传和分享猫咪照片
  <img width="3072" height="1728" alt="8185efe7a289aa1182bdab800e48db88" src="https://github.com/user-attachments/assets/45a3309f-4b90-4d7a-915e-58f9e60d7fd2" />


## 🛠️ 技术栈

### 后端
- Java 17
- Spring Boot 4.0.1
- Spring Data JPA
- MySQL 8.0

### 前端
- HTML5
- CSS3
- JavaScript (ES6+)
- 原生 DOM 操作

### AI 集成
- ChatECNU API

## 📦 项目结构

## 本地配置与启动

需要 JDK 17 和 MySQL。先创建 `campus_cats` 数据库。

首次克隆后，在项目根目录执行（已有 `.env` 时不要覆盖）：

```powershell
Copy-Item .env.example .env
```

编辑 `.env`，填写本机 `DB_USERNAME`、`DB_PASSWORD` 和新申请的 `LLM_API_KEY`。
此文件使用 **Java properties** 格式：每行 `KEY=value`，不要添加 `export`，也不要给值加引号；包含反斜杠时需写成 `\\`。
`.env` 和 `.env.*` 已被 Git 忽略，只有不含真实凭据的 `.env.example` 会提交。

在项目根目录运行：

```powershell
.\mvnw.cmd spring-boot:run
```

访问 http://localhost:8080 。IDE 运行时也请将工作目录设为项目根目录。
Spring Boot 通过 `spring.config.import` 自动把工作目录下的 `.env` 作为 properties 文件加载，
无需安装 dotenv 库或在终端手动导入。操作系统环境变量优先于 `.env`；修改配置后需要重启服务。
运行打包后的 JAR 时同样从当前工作目录读取 `.env`，密钥不会打包到 JAR 中。

`DB_PASSWORD` 必须通过 `.env` 或环境变量提供。`LLM_API_KEY` 可以暂时留空，
此时 AI 接口会提示尚未配置，不会向模型平台发起请求。

此前提交过的 API Key 和数据库密码应视为已暴露：请在 ChatECNU 平台撤销旧 Key、申请新 Key，
并更换实际使用的数据库密码后同步更新本地 `.env`。移除当前代码中的凭据不会删除 Git 历史中的旧值。

切换模型服务时，同时设置 `.env` 的 `LLM_API_URL`（完整 chat completions 地址）、`LLM_API_KEY` 和 `LLM_MODEL`（服务商提供的准确模型 ID），然后重启服务。

## 猫咪档案数据库

沿用 MySQL `campus_cats` 中的 `cats` 表，JPA 自动维护表结构。
保存 `name`（名字）、`location_name`（位置）、`description`（介绍）、`image_url`（图片地址）、`popularity`（点赞数），以及毛色、亲人标记和时间戳。
图片地址支持 HTTP/HTTPS 或本站路径，暂不在档案表单中上传图片文件。
空表首次启动时写入五只校园猫咪（陈皮、楚楚、幕布、生气、桃酥），已有数据不会被覆盖；照片使用 `static/art/cats/` 下的本地图片。

页面“猫咪档案”支持新增、编辑、点赞；首页数量和推荐猫咪也从数据库读取。
接口：`GET /api/cats`、`GET /api/cats/{id}`、`POST /api/cats`、`PUT /api/cats/{id}`、`POST /api/cats/{id}/like`。
新增和编辑接受 `name`、`locationName`、`description`、`imageUrl`、`color`、`isFriendly`；点赞数由后端维护，不能通过编辑覆盖。
点赞按点击累加，尚未做每人限赞。新增、编辑、删除档案仅管理员可用。
地图从档案读取有效坐标；AI 提示词每次回答时会从数据库读取当前猫咪档案。

## 高德地图：中北校区

在根目录 `.env` 填写以下三项，重启后进入“猫咪地图”：

```properties
AMAP_JS_KEY=Web端(JS API)的Key
AMAP_JS_SECURITY_CODE=该前端Key对应的安全密钥securityJsCode
AMAP_WEB_KEY=Web服务的Key
```

前端 Key 用于浏览器加载 JS API 2.0，会公开给浏览器；安全密钥通过后端 `/_AMapService` 固定上游代理添加，Web 服务 Key 仅用于后端查询校园地址，两者不会通过配置接口返回。
高德控制台需给前端 Key 配置实际访问域名（本地调试使用 localhost）；如为后端 Key 配置 IP 白名单，需允许本机出口 IP。
地址固定为上海市普陀区中山北路3663号，后端地理编码定位、缓存成功结果，初始缩放 17。
地图支持拖动、缩放、回到校园，已移除实时路况。标记不是猫咪的实时追踪。
猫咪坐标按高德 GCJ-02 的经度、纬度读取；空坐标或距离校园过远的旧演示坐标不会标注，也不会自动覆盖数据库。
未配置、网络失败或定位失败时页面会显示错误和重试入口。真实地图加载仍需填入有效 Key 后验证。

## 查看本机数据

MySQL 默认连接 `localhost:3306`，数据库 `campus_cats`，档案表 `cats`，照片信息表 `cat_photos`（以实体表名为准）。
可用 Navicat、MySQL Workbench 等工具连接本机，账号密码使用 `.env` 中的数据库配置；启动项目不要求打开这些管理工具。

```sql
SELECT id, name, location_name, description, image_url, popularity, longitude, latitude FROM campus_cats.cats;
SHOW VARIABLES LIKE 'datadir';
```

第一条查询档案，第二条查看 MySQL 自己管理的数据文件目录；数据不在前端 HTML 或项目目录里。
也可直接浏览 `http://localhost:8080/api/cats` 查看档案 JSON。图片字段存地址，上传照片文件位于项目的 `uploads/` 目录。

## 注册、登录与权限

访问主页会先进入登录页，普通用户先注册用户名和密码，再登录。用户名2–32位文字、数字、下划线或短横线，密码至少6位且最多72字节。
账号保存在 `app_users` 表，密码保存为 BCrypt 哈希。登录使用 HttpOnly 会话 Cookie，写入请求携带 CSRF token，退出会清除登录状态。
`app_users` 同时记录用户的生日、头像、个性签名、加入日期和累计登录天数：每次成功登录按自然日累计一次登录天数。点击页面右上角的账号按钮可以打开“我的资料”弹窗，上传头像、填写生日和个性签名；头像文件保存在项目工作目录的 `uploads/avatars/`。
管理员用户名固定为 `Anna`（保留注册名），首次启动从本地 `.env` 的 `ADMIN_PASSWORD` 初始化，已存在账号不会在启动时重置密码。
普通用户可浏览、点赞、使用AI和分享照片；只有管理员能新增、编辑、删除猫咪档案、删除照片。数量随增删自动更新。
编辑弹窗支持“取消”、右上角 ×、Esc 和点击遮罩关闭。

猫咪地图增加田家炳教育书院、16宿舍和夏雨岛三个常出没地点；16宿舍以高德“第十六宿舍(东门)”POI定位。
地点通过后端查询真实 POI 并限定在中北校区附近。必要时可在 `.env` 使用 `AMAP_SPOT_TIANJIABING`、`AMAP_SPOT_DORM16`、`AMAP_SPOT_XIAYUDAO` 覆盖坐标，格式为高德 GCJ-02 `经度,纬度`，修改后重启。

## 照片墙存储与管理

照片描述、上传者、图片URL、点赞数、上传时间存入 MySQL 的 `cat_photos` 表；图片文件存入项目工作目录 `uploads/`。
管理员登录后，每张照片下显示“删除照片”，二次确认后删除数据库记录，提交成功后清理对应的本地上传文件。普通用户不能删除，后端同样校验管理员权限。
仅清理上传器生成的 UUID 图片文件，不删除外部地址或上传目录外的文件。若文件已丢失仍可删除记录；若磁盘权限导致清理失败，记录仍删除并在服务日志中提示需手动清理。

点赞限制：按北京时间自然日，每个登录用户对每只猫咪、每张照片每天各限一次。记录保存在 daily_likes，数据库唯一约束阻止重复请求，次日自动恢复额度。
