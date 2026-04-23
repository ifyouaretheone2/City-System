# 城市街道项目管理系统（HTML + Java）

一个小体量、零第三方依赖的示例项目，支持街道工程项目的基础管理。

## 功能

- 项目列表查询
- 新增项目
- 编辑项目
- 删除项目
- 状态管理（未开始 / 建设中 / 已完成 / 延期）
- 优先级管理（高 / 中 / 低）

## 技术栈

- 前端：`web/index.html`（原生 HTML + CSS + JavaScript）
- 后端：`src/Main.java`（JDK 内置 `HttpServer`）
- 存储：内存存储（演示用途）

## 运行方式（Windows）

### 方式 1：直接双击

运行根目录下的 `run.bat`

### 方式 2：命令行

```powershell
javac -encoding UTF-8 -d out src/Main.java
java -cp out Main
```

启动后访问：

- [http://localhost:8080](http://localhost:8080)
- 若 8080 被占用，会自动尝试 8081、8082...

## 目录结构

```text
src/Main.java      # Java 后端与 REST API
web/index.html     # 前端单页
run.bat            # Windows 一键启动脚本
```

