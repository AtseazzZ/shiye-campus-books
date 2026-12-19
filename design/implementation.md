# 设计与接口　v1.0

## 组件与数据

`frontend/src/App.vue` 负责市集、详情、订单、账号和请求状态。`BookCover.vue` 展示本地书封或缺省封面。`PublishForm.vue` 处理表单及浏览器端校验。`api.js` 提供网络请求、日期金额显示和封面压缩。

`Api.java` 维护预置账号会话，将请求交给 `Market.java`。服务端校验业务字段，使用参数化 SQL 和 Spring 事务。`Cover.java` 对可选封面检查尺寸与格式并重新编码。`Errors.java` 为常见业务错误返回中文消息。`Model.java` 定义传输模型及允许的分类、成色。

| 实体 | 主键及关系 | 内容 |
|---|---|---|
| campus_user | id | 5 个固定的虚构昵称 |
| book | id，seller_id 指向 campus_user | 书名、作者、课程、分类、成色、售价、描述、封面和发布时间。每行一册，不合并同名书 |
| reservation | id，book_id 指向 book，buyer_id 指向 campus_user | 下单时间、取消时间、有效书籍编号。单册可有多条历史 |

下单时锁定目标书籍行，核对卖家身份后尝试建立订单。`cancelled_at` 为空时，生成列 `active_book_id` 等于书籍编号，唯一索引保证同一册至多一个有效订单。取消后生成列为空，不阻碍下一笔预留。可售状态通过关联有效订单得出，避免同时维护两份状态。

取消的更新条件同时包含订单号、会话买家和未取消状态。更新 0 行时只查询失败原因，不按书籍编号释放其他预留。即使上一位买家的请求晚于下一位买家的下单到达，新订单也不变。

## 接口

前缀为 `/api`。先获取会话，在后续请求中携带同源 Cookie。业务写操作需附 `X-Account`，值为页面加载时的预置账号 ID，服务端与当前会话交叉检查以拦截旧标签页操作。该值无法单独用于切换身份。账号切换本身面向教学演示，任何本机使用者都可以选择任一预置身份。

| 方法与路径 | 作用、输入和输出 |
|---|---|
| GET /session | 首次选小周，返回当前账号 ID、可选账号、分类与成色 |
| POST /session | JSON 对象中提供 `userId`，只接受预置账号 |
| GET /books | `q`、`category`、`status`（all/available/reserved）、`sort`（new/low/high）、`mine`、`page`，返回 items 和 total，每页 15 条 |
| GET /books/{id} | 书籍详情、卖家、available、reservedByMe |
| GET /books/{id}/cover | 发布时上传的封面，按 JPEG 返回。示例封面使用静态 WebP |
| POST /books | JSON 字段 title、author、category、quality、price 必填，course、note、cover 选填。cover 为 JPEG 数据 URL。成功 201，返回书籍 |
| POST /books/{id}/orders | 以当前身份预留，成功 201，返回本次订单 |
| GET /orders | 仅本人作为买家的订单，按下单时间倒序。订单状态由各自的 cancelledAt 判断 |
| POST /orders/{id}/cancel | 仅取消本人的有效订单，成功 200，返回已取消的原单 |

错误消息见响应的 `message`。400 输入不合规，401 会话过期，403 非下单本人，404 对象不存在，409 业务状态冲突，503 数据服务不可用。下单或取消时若网络中断，先刷新订单确认最终结果。

## 数据维护

`database/schema.sql` 和 `database/data.sql` 由应用启动时依次执行。演示书籍 ID 固定为 1–20，订单 ID 固定为 1–4。重启时已有的标价、时间和订单取消状态不被覆盖。库名默认 `campus_leaf`，集成测试使用 `campus_leaf_test`。不包含删除、清空或重建用户数据库的操作。标价使用 DECIMAL(6,2)，时间按北京时间展示。静态资源由 Spring Boot 同源提供，运行阶段不需要访问外部图片或字体服务。
