# 拾页 · 校园二手书交易平台

**v1.0　|　Vue 3 + Spring Boot 3 + MySQL 8　|　本地教学演示**

书籍在聊天群中发布后，同学很难知道哪一本仍然可售。拾页将一条发布对应到一本实物书，买家能查找书籍、下单预留、取消并查看历史，卖家能查看自己的发布和预留状态。每个预置账号都能承担两种角色。范围遵循任务单 B-01 至 B-06，不含账号注册、找回密码、支付、退款、物流、交易完成、评价或推荐。

## 运行

1. 解压整个项目，启动本机 MySQL 8 和 Java 17 或更高版本。已打包的 `shiye.jar` 包含 Vue 界面、静态资源、后端、建表和演示数据。运行打包版无需安装 Node 或 Maven。
2. Windows 双击 `start.cmd`，按提示输入本机 MySQL 密码。默认用户为 `root`，启动脚本使用当前进程的 `DB_PASSWORD`，密码不写入项目。也可以设置环境变量后直接执行 `java -jar shiye.jar`。
3. 启动完成后访问 [本机市集](http://127.0.0.1:8186/)。停止服务时在启动窗口按 `Ctrl+C`。已在运行时直接打开网址即可，避免重复启动。如果端口被占用，可在新终端设置 `$env:APP_PORT='8190'` 后运行 `.\start.cmd`，浏览器换用对应端口。

默认连接 `127.0.0.1:3306`，首次启动自动创建独立库 `campus_leaf`，需有建库建表权限。重复启动只补充缺失的固定演示数据，保留发布和取消历史。可用 `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USER` 和 `DB_PASSWORD` 配置数据库。使用空的专用库。程序仅监听本机回环地址，适用于教学演示。预置账号可以直接互换，不能作为真实身份认证或公网交易系统使用。

## 三分钟演示

- 右上角默认是小周。搜索“高等数学”，打开小林发布的《高等数学（上册）》，点击“下单预留”。成功页显示订单号。
- 切换为小陈，查找同一本。它显示“已预留”，无法再次下单。开启“只看可售”后它不会出现。
- 切回小周，进入“我的订单”，先选择保留，再确认取消。切回小陈后可以重新预留。小周的旧订单仍在“已取消”中。
- 在任一账号点击“发布书籍”，遗漏作者或填写不合规价格时检查表单能否保留内容。发布成功后在“我的发布”查看。上传封面可选，未提供图片时由书名和作者生成封面。
- 同时演示两个不同用户时使用普通窗口与无痕窗口，或两个不同浏览器。同一浏览器的普通标签页共享会话。

## 工程入口

| 位置 | 内容 |
| --- | --- |
| [requirements/spec.md](requirements/spec.md) | 系统边界、8 条功能和 4 条非功能需求、暂定决策、3 个详细用例与验收条件 |
| [requirements/use-cases.svg](requirements/use-cases.svg) / [PNG](requirements/use-cases.png) | 完整用例图源文件与阅读版 |
| [database/schema.sql](database/schema.sql) / [data.sql](database/data.sql) | 数据模型、有效订单唯一约束及虚构数据 |
| [design/implementation.md](design/implementation.md) | 模块、接口、并发和订单状态说明 |
| [records/verification.md](records/verification.md) | 验证方法、证据与复测命令 |
| [records/course.md](records/course.md) | AI 使用范围、人工确认项和课堂记录模板 |
| `frontend/src/` / `backend/src/` | Vue 源码、Java 源码和 MySQL 集成测试 |

## 源码运行与重新打包

本机验证环境为 Node 22.18、npm 10、Maven 3.9.9、JDK 21 编译到 Java 17，MySQL 8.0.44。执行目录为项目根目录。

```powershell
# 构建前端。后端打包时会读取 frontend/dist 和 database 下的 SQL
Set-Location frontend
npm ci
npm run build
Set-Location ../backend
mvn clean package
Set-Location ..
# 关闭旧服务后再替换运行包
Copy-Item backend/target/shiye.jar shiye.jar -Force
.\start.cmd
```

后端开发可通过 IDE 导入 `backend/pom.xml`，设置运行环境变量 `DB_PASSWORD` 后运行 `cn.shiye.books.CampusBooks`。前端开发在 `frontend` 内执行 `npm ci`、`npm run dev`，Vite 将 `/api` 转发至本机 8186。如需自定义转发地址，启动 Vite 前设置 `API_TARGET`。测试需显式开启 `RUN_MYSQL_TESTS=true`，详见验证记录。

## 课程信息

这是一份本地开发包。组号、组长与成员账号、分工、私有仓库、看板、本人 Issue、lab1 / lab2 / lab3 阶段提交哈希及成果链接均待实际小组登记。请按课程渠道提交个人身份资料。实验报告、互评和个人贡献由本人根据实际工作完成。本地测试无法代替课堂互评。
