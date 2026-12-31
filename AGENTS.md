# 开发协作约定（所有 Agent / 所有会话必须遵守）

## 1. 分支约定（最重要，防止开发不同步）

- **唯一共享开发分支：`origin/dev`**。所有功能一律基于它开发，成果一律推回它。
- **会话开始的第一件事**：无论平台自动切到了什么分支（通常是 `trae/agent-*`，且可能基于过时的 main），必须先对齐最新共享进度：

  ```bash
  git fetch origin dev
  git reset --hard FETCH_HEAD
  ```

- **每完成一个功能切片（或会话结束前）**：推回共享分支：

  ```bash
  git push origin HEAD:dev
  ```

  当前本地分支叫什么名字无所谓，推送目标始终是 `dev`。
- push 前先 `git fetch origin dev`，若远程有新提交，合并/变基后再推。
- 若发现远程 `dev` 意外回退（曾被环境初始化覆盖过），以远程 `trae/agent-*` 分支中最新进度为准恢复：`git fetch origin trae/agent-<最新> && git reset --hard FETCH_HEAD`。
- 不向 `main` 推送（main 只保留用户初始上传，由用户自行管理）；不要在各自 `trae/agent-*` 分支上孤立开发。
- git 身份（仓库级，缺失时设置）：`git config user.name "quiz-dev" && git config user.email "quiz-dev@local"`。

## 2. 项目概况

- 仓库：微信付费刷题小程序（职业技能/安全生产培训机构的付费课程+刷题系统）。
- 三端目录：
  - `backend/`：RuoYi-Vue-Plus 6.1.0 单体 + `ruoyi-quiz` 业务模块（Spring Boot 3、Sa-Token 管理端鉴权、`/api/**` 学员端独立 Redis 会话鉴权）。
  - `frontend/`：plus-ui 6.1.0 管理端（Vue3）。
  - `miniprogram/`：uni-app Vue3 微信小程序端。
- 需求文档：根目录 `微信刷题小程序-需求文档.md`，一切需求以它为准；范围边界见其 §5.8。
- 金额单位分、时长单位秒；兑换码库存 SHA-256 哈希；学员端接口前缀 `/api`。

## 3. 本地开发环境信息（2026-12-31 确认）

### 本机

- JDK 21：`D:\software\jdk\jdk21\jdk-21.0.13.1_windows-x64_bin\jdk-21.0.13.1`（系统默认 PATH 上是 JDK 1.8，启动后端必须显式用此路径）。
- Node v24.21.0 / npm 11.19.0。
- 本机 MySQL 客户端 `mysql` 不可用，直连数据库可用后端依赖的 `mysql-connector-j-8.0.33.jar`（`~/.m2`）。

### 开发数据库（dev，`application-dev.yml` 使用）

- MySQL：`jdbc:mysql://10.254.21.159:3306/wx_quiz_dev`（账号密码见 `application-dev.yml`）。
- Redis：`192.168.10.126:6379`（复用 192.168.10.126 上的 Redis，密码见 `application-dev.yml`）。

### 192.168.10.126 上的公共组件

| 组件 | 版本 | 端口 | 账号 |
| --- | --- | --- | --- |
| MySQL | 8.0.46 | 3306 | root（密码见 `application-dev.yml`） |
| Redis | 8.12.2 Windows x64 | 6379 | 有密码（见 `application-dev.yml`） |
| MinIO | RELEASE.2025-07-23 | API 9000 / 控制台 9001 | 见 `application-dev.yml` |

### 微信小程序

- AppID：`wxfc1bb94f74df5eee`
- AppSecret：已配置在 `application.yml` 的 `quiz.wx.secret`，此处不重复记录。

### 本地启动方式

- 后端（端口 8080）：`backend\ruoyi-admin\target` 下执行
  `& "D:\software\jdk\jdk21\jdk-21.0.13.1_windows-x64_bin\jdk-21.0.13.1\bin\java.exe" -Dfile.encoding=UTF-8 -jar ruoyi-admin.jar --spring.profiles.active=dev`
  （或 IDE 中启动 `DromaraApplication`，需将项目 JDK 指向上述 JDK21）。
- 管理端前端（端口 5173）：`frontend` 下 `npm run dev`。
- 小程序 H5 模式：`miniprogram` 下 `npm run dev:h5`；微信真机/开发者工具模式 `npm run dev:mp-weixin`。

## 4. 工作约定

- 回复与代码注释一律使用中文。
- 新建文件前先确认同名文件是否已存在（曾发生过覆盖事故）。
- 遵守所在模块既有代码风格与既有工具（MapstructUtils/@AutoMapper/RedisUtils 等）。
- 每完成一个功能切片即 `git commit`（中文 message：`feat(模块): 描述`），并推送 `origin/dev`。
