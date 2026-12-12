# 成员 C｜图书借阅计算规则与业务侧模式证据

供 D 汇总进《MiniSpring 项目设计文档》的「计算模型」「执行模型」与「十一处模式应用矩阵」。
以下方法名、类名与测试标识均与 `feature/c-library` 分支上的真实代码一致。

## 1. 图书借阅计算模型（需求 → 可计算规则）

### 1.1 输入、状态与输出

- 输入：`BorrowRequest(borrowerId, role, bookId)`；归还输入为 `bookId`。
  - `role ∈ {STUDENT, TEACHER}`，见 `BorrowerRole`。
- 系统状态：`BookStore` 内每本 `Book` 的当前 `BookState`；
  `BorrowRecordStore` 内成功记录列表；`BorrowEventPublisher` 的监听器列表。
- 输出：成功返回 `BorrowRecord(borrowerId, bookId, loanDays)`；
  失败抛出 `BookStateException`（状态拒绝）或 `IllegalArgumentException`（未知图书）。

### 1.2 借期规则表

| 角色 | 策略类 | `loanDays()` | 验证 |
| --- | --- | --- | --- |
| `STUDENT` | `StudentPolicy` | 14 | `LibraryBusinessTest.studentBorrowUsesFourteenDays`（L01） |
| `TEACHER` | `TeacherPolicy` | 30 | `LibraryBusinessTest.teacherBorrowUsesThirtyDays`（L02） |

`BorrowPolicyRouter.route(role)` 每次请求按角色选择统一 `BorrowPolicy`，工作流不直接依赖具体策略。

### 1.3 状态转换表（规则归属在三个 `BookState` 实现中）

| 当前状态 | 借阅 | 归还 |
| --- | --- | --- |
| `AVAILABLE` | 允许：`loanDays` 按角色计算 → `BORROWED` → 记录 +1 → 事件 +1 | 拒绝，状态不变（`AvailableState.ensureReturnable` 抛异常） |
| `BORROWED` | 拒绝，状态/记录/事件均不变（`BorrowedState.ensureBorrowable` 抛异常） | 允许 → `AVAILABLE` |
| `MAINTENANCE` | 拒绝，状态/记录/事件均不变 | 拒绝，状态不变 |

三个状态实现为无字段单例（`INSTANCE`），`Book` 只保存当前 `BookState` 引用：
- `Book.ensureBorrowable()` / `Book.markBorrowed()`
- `Book.ensureReturnable()` / `Book.markReturned()`

### 1.4 借阅执行顺序（模板方法固定）

`AbstractBorrowWorkflow.borrow(...)` 声明为 `final`，步骤顺序固定：

1. `bookStore.require(request.bookId())` —— 查书，不存在即 `IllegalArgumentException`；
2. `book.ensureBorrowable()` —— **先于任何状态变更和业务写入**；
3. `policyRouter.route(request.role()).loanDays()` —— 计算借期；
4. `book.markBorrowed()` —— 标记借出；
5. `recordStore.save(record)` —— 保存记录；
6. `publishSuccess(record)` —— **唯一受控扩展点，仅在写入成功后调用一次**；
7. 返回 `record`。

`LibraryBorrowWorkflow.publishSuccess(...)` 覆写为
`publisher.publish(new BorrowSucceededEvent(record))`，同步逐个调用监听器。
`returnBook(...)` 同样为 `final`：查书 → `ensureReturnable()` → `markReturned()`；非 `BORROWED` 状态拒绝且不产生事件。

**不变式**：被拒绝的借阅/归还，图书状态、记录数与成功事件数三者均保持原值；
一次成功借阅恰好产生一条记录与一次事件，事件携带的记录对象与返回对象为同一实例。

### 1.5 两个代表性计算案例

**案例 A（成功）**：`borrow(S01, STUDENT, B-001)`，`B-001` 初始 `AVAILABLE`
→ 可借检查通过 → `StudentPolicy` 得 14 → 状态 `BORROWED`
→ 记录 `(S01, B-001, 14)` 一条 → 事件一条。
对应 `LibraryBusinessTest.studentBorrowUsesFourteenDays` 与
`LibraryBorrowIntegrationTest.realContainerAssemblySupportsBorrowWithEventsAndProxy`。

**案例 B（拒绝）**：先成功借出 `B-001`，再 `borrow(S02, TEACHER, B-001)`
→ `BorrowedState.ensureBorrowable` 抛 `BookStateException`
→ 状态仍为 `BORROWED`、记录数仍为 1、事件数仍为 1。
对应 `LibraryBusinessTest.repeatedBorrowIsRejectedWithoutSideEffects`（L03）。

## 2. 业务侧模式证据

| 模式 | 主要类 / 接口 | 关键方法 | 运行时证据（可观察） | 替代方案与取舍 |
| --- | --- | --- | --- | --- |
| 策略 | `BorrowPolicy`、`StudentPolicy`、`TeacherPolicy`、`BorrowPolicyRouter` | `route(role)`、`loanDays()` | L01 得 14、L02 得 30；新增身份只加策略与路由分支，不改工作流 | 直接在流程里 `if/else`：类更少，但每次改借期都要动主流程 |
| 状态 | `BookState` + `AvailableState`/`BorrowedState`/`MaintenanceState` | `ensureBorrowable`、`ensureReturnable`、`onBorrow`、`onReturn` | L03–L05：三态的借/还结果与拒绝不变式；`stateName()` 可读 | 集中用字符串 `switch`：少三个类，但判断分散、易漏拒绝对称性 |
| 模板方法 | `AbstractBorrowWorkflow`、`LibraryBorrowWorkflow` | `final borrow()`、`final returnBook()`、`publishSuccess()` 钩子 | T15 容器集成中借期、记录、事件、AOP 轨迹同时成立；钩子只在写后触发一次 | 子类完全覆写流程：灵活但无法保证「校验先于写入」的顺序不变式 |
| 观察者 | `BorrowEventPublisher`、`BorrowListener`、`BorrowSucceededEvent` | `addListener`、`publish` | 业务侧测试确认每次成功恰好一次事件；T15 中审计与通知两个监听器各收到同一 `record` 实例 | 工作流直接调用通知：简单，但借阅主流程与渠道耦合，换短信要改主流程 |
| 适配器 | `NoticeSender`（C 提供接口）、D 的 `SmsNoticeAdapter`/`LegacySmsClient` | `send(recipient, message)` → `pushText(phone, text)` | 由 D 在 T17/L07–L08 验证；C 的通知文案契约为 `借阅成功:{bookId}:{loanDays}天` | 借阅监听器直接依赖短信 SDK：换邮件要改监听器主体 |

## 3. C 负责的测试与真实结果

`mvn clean verify`：共 33 项测试全部通过（A/B 原 26 项 + C 新增 7 项），Failures=0、Errors=0、Skipped=0。

| 标识 | 测试类.方法 | 检查内容 |
| --- | --- | --- |
| L01 | `LibraryBusinessTest.studentBorrowUsesFourteenDays` | 14 天、`BORROWED`、记录 +1 |
| L02 | `LibraryBusinessTest.teacherBorrowUsesThirtyDays` | 30 天、记录 +1 |
| L03 | `LibraryBusinessTest.repeatedBorrowIsRejectedWithoutSideEffects` | 重复借被拒，状态/记录/事件不变 |
| L04 | `LibraryBusinessTest.maintenanceRejectedAndReturnAllowsReborrow` | 维修书拒借；归还后复借，两次借期正确 |
| L05 | `LibraryBusinessTest.rejectedReturnKeepsStateAndRecords` | `AVAILABLE`/`MAINTENANCE` 归还被拒且状态不变 |
| T16 发布侧 | `LibraryBusinessTest.successfulBorrowPublishesExactlyOneEvent` | 一次成功 = 一个事件，且携带同一记录实例 |
| T15 | `LibraryBorrowIntegrationTest.realContainerAssemblySupportsBorrowWithEventsAndProxy` | 真实容器按 `LibraryOperations` 取代理；14 天、记录、两监听器、4 阶段 AOP 轨迹、`BeanAccessStats(4,4,0)` |

说明：B06 中「通知与审计监听器各收到一次」在 C 侧用两个 `BorrowListener` 测试替身验证发布语义；
`NoticeListener` / `AuditListener` 的具体实现与 L06–L08、T16–T18 由 D 在装配层完成。
