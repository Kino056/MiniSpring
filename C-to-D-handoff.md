# 成员 C 向 D 的交接说明（图书借阅主流程）

## 1. 交付内容

C 已完成 `demo-library` 模块的借阅主流程，可在 `feature/c-library` 分支获取。交付：

- 领域对象与状态模式：`Book`、`BookState` + `AvailableState`/`BorrowedState`/`MaintenanceState`；
- 借期策略与路由：`BorrowPolicy`、`StudentPolicy`(14天)、`TeacherPolicy`(30天)、`BorrowPolicyRouter`；
- 仓储：`BookStore`、`BorrowRecordStore`；
- 模板方法工作流：`AbstractBorrowWorkflow`（final 借/还流程）与 `LibraryBorrowWorkflow`（发布成功事件）；
- 事件发布：`BorrowSucceededEvent`、`BorrowListener`、`BorrowEventPublisher`；
- 对外服务：`LibraryOperations`、`LibraryService`（`borrow` 标了 `@Monitored`）；
- 通知契约接口：`NoticeSender`（供你实现邮件与短信渠道）。

测试：`LibraryBusinessTest`（L01–L05 + 发布侧，6 项）、`LibraryBorrowIntegrationTest`（T15，真实容器装配，1 项）。
`mvn clean verify` 当前共 33 项测试全部通过（A/B 原 26 + C 新增 7）。

## 2. 给 D 的公开契约

```java
// 业务接口：一律按接口取，不要按 LibraryService 具体类取（JDK 代理）
LibraryOperations library = context.getBean(LibraryOperations.class);
BorrowRecord record = library.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001"));
library.returnBook("B-001");

// 事件监听器：实现这个接口
BorrowListener listener = event -> { /* event.record() 为 BorrowRecord */ };

// 事件发布器：容器启动后绑定一次，不要每次借阅重复绑定
BorrowEventPublisher publisher = context.getBean(BorrowEventPublisher.class);
publisher.addListener(auditListener);   // 审计
publisher.addListener(noticeListener);  // 通知
```

关键类型所在包：

| 类型 | 包 |
| --- | --- |
| `LibraryOperations` / `LibraryService` | `edu.whu.minispring.library` |
| `BorrowRequest` / `BorrowRecord` / `BorrowerRole` / `Book` | `edu.whu.minispring.library.domain` |
| `BorrowSucceededEvent` / `BorrowListener` / `BorrowEventPublisher` | `edu.whu.minispring.library.event` |
| `NoticeSender`（你要实现的通知接口） | `edu.whu.minispring.library.notice` |
| `BookStore` / `BorrowRecordStore` / 策略 / 工作流 | `edu.whu.minispring.library.workflow` |

## 3. 业务 Bean 清单（显式注册名称，可与实际调整）

```java
context.register("bookStore", BookStore.class, ScopeType.SINGLETON);
context.register("borrowRecordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
context.register("studentPolicy", StudentPolicy.class, ScopeType.SINGLETON);
context.register("teacherPolicy", TeacherPolicy.class, ScopeType.SINGLETON);
context.register("policyRouter", BorrowPolicyRouter.class, ScopeType.SINGLETON);
context.register("borrowPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
context.register("borrowWorkflow", LibraryBorrowWorkflow.class, ScopeType.SINGLETON);
context.register("libraryService", LibraryService.class, ScopeType.SINGLETON);
// 通知渠道（你负责）：两种配置都用同一个名字 libraryNotice 供 NoticeListener 注入
context.register("libraryNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
// 或短信：
context.register("legacySmsClient", LegacySmsClient.class, ScopeType.SINGLETON);
context.register("libraryNotice", SmsNoticeAdapter.class, ScopeType.SINGLETON);
```

所有 C 的容器组件都标了 `@Component`，也可用 `context.scan("edu.whu.minispring.library")` 一次登记；但通知渠道请保持显式注册，避免邮件/短信两个 `NoticeSender` 实现按类型冲突。

## 4. 装配顺序要点（与 B 交接文档一致）

1. `start()` 之前完成 register/scan；
2. 先取 `BookStore` 并 `add(new Book("B-001"))` 等样例（可借、维修可用 `MaintenanceState.INSTANCE`）；
3. `start()` 后取 `BorrowEventPublisher`，按「审计 → 通知」顺序各 `addListener` 一次；
4. 再按 `LibraryOperations` 取服务并借阅；
5. C 的工作流在成功写入记录后同步发布一次 `BorrowSucceededEvent`；借阅被拒绝（重复借、维修中）时不改状态、不加记录、不发事件，异常为 `BookStateException`。

## 5. 联验提示

- AOP 轨迹只有 4 个框架阶段：`log-enter → timer-start → timer-end → log-exit`；`target` 事件是 A/B 框架测试里的测试 Bean 自己记的，业务服务不产生它，断言时按 4 阶段写。
- 按实现类 `LibraryService` 取已代理的 Bean 会类型错误，必须用 `LibraryOperations`。
- 我把集成测试命名为 `LibraryBorrowIntegrationTest`，把 `LibraryIntegrationTest` 这个类名的位置留给你的 T16/T18 装配测试。
- 图书通知文案可用 `借阅成功:图书编号:借期天数`，`BorrowRecord` 提供 `bookId()` 与 `loanDays()`。
