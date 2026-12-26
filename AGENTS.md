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

## 3. 工作约定

- 回复与代码注释一律使用中文。
- 新建文件前先确认同名文件是否已存在（曾发生过覆盖事故）。
- 遵守所在模块既有代码风格与既有工具（MapstructUtils/@AutoMapper/RedisUtils 等）。
- 每完成一个功能切片即 `git commit`（中文 message：`feat(模块): 描述`），并推送 `origin/dev`。
