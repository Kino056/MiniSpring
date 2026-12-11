# 成员 B 向 C、D 的框架交付说明

## 1. 交付内容

B 已向业务模块提供以下能力：

- JDK 动态代理和 `@Monitored` 方法增强；
- 日志、计时拦截器责任链和可观察调用轨迹；
- `MetricsBeanFactory` 外部 Bean 查询统计；
- `@Component` 与 `MiniApplicationContext.scan(...)` 组件扫描；
- 与 A 的容器核心完成联调，包括构造器注入、生命周期、作用域和代理接入。

当前完整测试为 26 项，执行 `mvn clean verify` 全部通过。

## 2. 可使用的公共 API

统一从 `edu.whu.minispring.core.MiniApplicationContext` 进入：

```java
try (var context = new MiniApplicationContext()) {
    context.register("service", ServiceImpl.class, ScopeType.SINGLETON);
    // 或者：context.scan("edu.whu.minispring.library");

    context.start();
    ServiceOperations service = context.getBean(ServiceOperations.class);
    service.execute();
}
```

业务模块可以使用：

| API/注解 | 用途 |
| --- | --- |
| `register(name, type, scope)` | 显式登记 Bean，基础 Demo 推荐使用 |
| `scan(basePackage)` | 扫描直接标记 `@Component` 的具体类，统一按单例登记 |
| `start()` | 结束登记并进入可查询状态 |
| `getBean(name/type)` | 按名称或类型获取 Bean；代理 Bean 应按业务接口获取 |
| `getBeanAccessStats()` | 获取 Bean 外部查询统计快照 |
| `getInvocationEvents()` | 获取 AOP 调用事件快照 |
| `@Qualifier("beanName")` | 构造器存在同接口多个实现时按名称选择 |
| `@Init` / `@Destroy` | 声明初始化和销毁回调 |
| `@Monitored` | 标在实现类的 public 业务方法上 |
| `@Component` | 标记可扫描的具体组件类 |

`scan(...)` 仅支持普通 classpath 编译输出目录，不扫描 JAR，并且必须在 `start()` 前调用。

## 3. AOP 接入约束

被监控的服务必须实现业务接口，`@Monitored` 必须写在实现类的 public 方法上：

```java
public interface LibraryOperations {
    BorrowRecord borrow(BorrowRequest request);
}

@Component
public final class LibraryService implements LibraryOperations {
    public LibraryService(AbstractBorrowWorkflow workflow) {
        // 保存依赖
    }

    @Override
    @Monitored
    public BorrowRecord borrow(BorrowRequest request) {
        // 调用借阅流程
    }
}
```

调用方和构造器依赖都使用 `LibraryOperations`，不要使用 `LibraryService`：

```java
LibraryOperations library = context.getBean(LibraryOperations.class);
```

一次受监控的正常或异常调用都应产生以下阶段：

```text
log-enter → timer-start → timer-end → log-exit
```

普通方法以及 `equals`、`hashCode`、`toString` 不产生监控事件。业务方法抛出的运行时异常会保持原类型、原实例继续向外传播。

## 4. 访问统计语义

统计只计算通过 Context 发起的 `getBean(...)`：

- 一次成功查询：`totalRequests + 1`、`successfulRequests + 1`；
- 一次失败查询：`totalRequests + 1`、`failedRequests + 1`；
- 构造器依赖的内部递归查询不计数；
- 读取统计、注册、启动和关闭不计数；
- 启动前或关闭后的查询拒绝记为失败请求。

例如一次外部查询创建服务并注入多个依赖，统计仍为：

```java
new BeanAccessStats(1, 1, 0)
```

## 5. C 的接入任务：图书借阅主流程

C 合入时请完成以下检查：

1. `LibraryService` 实现 `LibraryOperations`。
2. 在 `LibraryService.borrow(...)` 的实现方法上添加 `@Monitored`。
3. 将服务、仓储、借期策略、工作流和事件发布器注册为组件。
4. `Book`、`BorrowRequest`、`BorrowRecord` 等业务数据对象由业务流程创建，不必交给容器。
5. 独立业务测试通过后，再通过 Context 按 `LibraryOperations` 获取服务。
6. 验证重复借阅被拒绝、归还后可复借、成功事件只发布一次。

显式注册示例，名称可根据 C 的实际类名调整：

```java
context.register("bookStore", BookStore.class, ScopeType.SINGLETON);
context.register("borrowRecordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
context.register("studentPolicy", StudentPolicy.class, ScopeType.SINGLETON);
context.register("teacherPolicy", TeacherPolicy.class, ScopeType.SINGLETON);
context.register("policyRouter", BorrowPolicyRouter.class, ScopeType.SINGLETON);
context.register("borrowPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
context.register("borrowWorkflow", LibraryBorrowWorkflow.class, ScopeType.SINGLETON);
context.register("libraryService", LibraryService.class, ScopeType.SINGLETON);
```

如果改用扫描，则给上述容器组件添加 `@Component`，再调用：

```java
context.scan("edu.whu.minispring.library");
```

## 6. D 的接入任务：场地、通知与最终装配

### 6.1 场地模块

场地存在两个 `NoticeSender` 实现，`VenueService` 的构造器参数需要限定邮件实现：

```java
public VenueService(
        VenueStore store,
        @Qualifier("emailNotice") NoticeSender noticeSender) {
    // 保存依赖
}
```

登记名称必须与限定符一致：

```java
context.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
context.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
context.register("campusNotice", CampusNoticeSender.class, ScopeType.SINGLETON);
context.register("venueService", VenueService.class, ScopeType.SINGLETON);
```

`VenueService.reserve(...)` 如果需要展示 AOP，应实现 `VenueOperations`，并在实现方法上添加 `@Monitored`。

### 6.2 图书通知装配

邮件和短信演示分别创建一个 Context。两种配置都将当前通知渠道登记为同一个名称 `libraryNotice`，供 `NoticeListener` 注入：

```java
// 邮件场景
context.register("libraryNotice", EmailNoticeSender.class, ScopeType.SINGLETON);

// 短信场景
context.register("legacySmsClient", LegacySmsClient.class, ScopeType.SINGLETON);
context.register("libraryNotice", SmsNoticeAdapter.class, ScopeType.SINGLETON);
```

Context 启动后获取发布器和监听器，按“审计 → 通知”顺序各绑定一次，再调用借阅服务。不要在每次借阅前重复绑定监听器。

D 还需要在父 POM 中登记 `demo-library`、`demo-venue`，并在 `minispring-tests` 中增加对应测试依赖。

## 7. C、D 合入后的联合验收

业务模块合入后，按以下顺序验收：

1. 先运行 C、D 各自的纯业务单测。
2. 通过真实 Context 装配场地业务，验证限定符、通知和 AOP。
3. 通过真实 Context 装配图书业务，验证借阅、事件、审计、通知和 AOP。
4. 检查一次监控调用的事件顺序。
5. 检查一次带构造器注入的外部查询只统计一次。
6. 最后在仓库根目录运行完整构建。

```powershell
mvn clean verify
```

如使用约定的集成测试类名，可以分别运行：

```powershell
mvn -pl minispring-tests -am "-Dtest=VenueIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -pl minispring-tests -am "-Dtest=LibraryIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

最终至少核对：

```java
assertEquals(
        List.of("log-enter", "timer-start", "timer-end", "log-exit"),
        context.getInvocationEvents().stream()
                .map(InvocationEvent::phase)
                .toList());
```

如果同一个测试中调用了多个受监控方法，应按每次调用四个阶段分组核对，而不是假设事件列表只有四项。

## 8. 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 按实现类获取代理失败 | JDK 代理只能按业务接口获取 |
| 标了 `@Monitored` 但没有轨迹 | 注解应写在实现类的 public 方法上，并通过代理调用，不能使用 `this.method()` 自调用 |
| 提示多个同类型 Bean | 在构造器参数上添加与注册名一致的 `@Qualifier` |
| 查询统计数量过多 | 检查是否在测试或装配代码中重复调用了 Context 的 `getBean(...)` |
| `scan(...)` 在启动后失败 | 所有扫描和显式注册必须在 `start()` 前完成 |
| 监控类没有接口时报错 | 给服务提取业务接口，通过接口调用 |

## 9. 当前交付边界

B 已完成框架层实现、A/B 联调和扫描测试。当前仓库尚未包含 C、D 的完整业务模块，因此图书与场地的最终集成验收不能提前标记为完成。C、D 合入后，B 负责协助核对调用轨迹和访问统计。
