# 项目规则：分支同步约定（每个会话开始时必须执行）

- **唯一共享开发分支是 `origin/dev`**，所有 agent、所有会话都在它之上开发，防止不同步。
- **会话开始第一件事**（平台默认切的 `trae/agent-*` 分支可能基于过时的 main）：

  ```bash
  git fetch origin dev
  git reset --hard FETCH_HEAD
  ```

- **每完成一个功能切片或会话结束前**，必须推回共享分支：

  ```bash
  git push origin HEAD:dev
  ```

- push 前先 `git fetch origin dev`，远程有新提交则合并/变基后再推。
- 详细协作约定见仓库根目录 `AGENTS.md`；需求以根目录 `微信刷题小程序-需求文档.md` 为准。
- 回复与代码注释一律使用中文；新建文件前先确认同名文件不存在。
- git 身份缺失时设置：`git config user.name "quiz-dev" && git config user.email "quiz-dev@local"`。
