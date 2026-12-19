# 拾页 v1.0 验证记录

2026 年 12 月 15 日在 Windows 本机使用 Java、MySQL 8.0.44 和 Chrome 验证。前端执行 `npm run build`，后端运行 `mvn clean package` 并打开 MySQL 测试开关。以下为本次实测范围，未进行生产环境负载评估。

## 实测结果

| 项目 | 操作和结果 | 证据 |
|---|---|---|
| 业务接口及事务 | 4 项集成测试全部通过，失败、错误和跳过均为 0 | [Surefire 汇总](mysql-tests.txt) · [测试源文件](../backend/src/test/java/cn/shiye/books/MarketTest.java) |
| 同册竞争 | 5 轮各 8 个并发请求，每轮一次成功，其余冲突，数据库有效订单数均为 1 | `simultaneousBuyers` |
| 取消条件 | 拒绝非买家取消。买家取消后另一人预留，旧请求再次到达时新订单仍然有效 | `cancelAndLateRepeat` |
| 发布及角色 | 校验价格上下界、非法价格、空书名、作者与课程检索、本人发布过滤、自购限制、会话与账号切换 | `publishSearchAndValidation`、`apiSessionAndOwnership` |
| 浏览器流程 | 390 像素宽下验证缺少作者、错误价格、图片压缩上传、发布、刷新读回、切换账号下单、取消及保留历史。桌面端再次预留并核对原订单、分页、搜索及价格升序 | [浏览器测试输出](browser-tests.txt) |
| 同库重复初始化 | 第二个进程连接已有 QA 数据库，脚本前后均为 22 本书、9 笔订单、3 笔已取消。测试期间另有新增数据 | MySQL 计数与服务启动检查 |
| 成品运行 | `start.cmd` 连接独立的 `campus_leaf`。首次运行和重启后再次读取到 5 个预置账号、20 本示例书籍 | [桌面截图](desktop.png) · [手机截图](mobile.png) |
| 布局 | 在 320、390、820、1440 像素视口下检查市集，未见整页横向溢出或加载失败的图片。窄屏分类区独立滚动 | Chrome 截图与页面测量 |

## 复测

数据库集成测试使用固定的 `campus_leaf_test` 测试库，会写入虚构书目与订单。测试默认关闭，防止普通打包时误写测试数据。在项目根目录打开 PowerShell 运行以下命令。使用项目根目录的 `start.cmd` 即可直接演示，无需另行运行测试。

```powershell
$secret = Read-Host 'MySQL password' -AsSecureString
$env:DB_PASSWORD = [Net.NetworkCredential]::new('', $secret).Password
$env:RUN_MYSQL_TESTS = 'true'
Set-Location backend
mvn test
Remove-Item Env:DB_PASSWORD, Env:RUN_MYSQL_TESTS
```

用两个不同浏览器或普通窗口与无痕窗口，分别选择小周和小陈，打开小林的一册可售书并同时确认下单。只有一人应获得有效订单。由成功一方取消，刷新后另一方可以下单。更完整的验收条件见 [需求与验收草案](../requirements/spec.md)。
