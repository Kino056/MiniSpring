# MiniSpring

这是软件构造课程的 Java 多模块项目。核心容器负责 Bean 注册、构造器注入、作用域和生命周期，并提供接口代理及外部查询统计。场地登记和图书借阅通过真实容器装配。

| 模块 | 内容 |
| --- | --- |
| `minispring-core` | IoC、AOP、Bean 查询统计及目录组件扫描 |
| `demo-venue` | 场地登记、模拟邮件与校内通知 |
| `demo-library` | 借阅规则、成功事件与审计、模拟邮件和短信适配 |
| `minispring-tests` | JUnit 5 框架、业务和真实容器集成测试 |

## 构建与验证

在父 `pom.xml` 所在目录执行。用 JDK 21 和 Maven 3.9，先用 `mvn -v` 检查 Java 版本。首次构建要能解析 Maven 依赖。

```powershell
mvn clean verify
```

分别验证两套业务。场地测试核对登记记录、回执、邮件限定符和代理。图书测试核对邮件、短信、审计、失败借阅和代理。

```powershell
mvn -pl minispring-tests -am "-Dtest=VenueIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -pl minispring-tests -am "-Dtest=LibraryIntegrationTest,SmsNoticeAdapterTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

全量和定向测试的结果写入 `minispring-tests/target/surefire-reports/`。三个业务演示入口在构建后可直接运行。下列 classpath 使用 Windows 的 `;` 分隔，Linux/macOS 改用 `:`。

```powershell
java -cp "minispring-core/target/classes;demo-venue/target/classes" edu.whu.minispring.venue.VenueDemo
java -cp "minispring-core/target/classes;demo-library/target/classes" edu.whu.minispring.library.LibraryDemo
java -cp "minispring-core/target/classes;demo-library/target/classes" edu.whu.minispring.library.LibraryDemo sms
```

场地案例演示活动 `A-801` 登记及回执。图书案例用独立容器演示邮件和短信，通过同一个 `libraryNotice` 名称装配通知监听器。短信失败映射由 `SmsNoticeAdapterTest` 验证。图书已写入借阅记录后同步通知，通知发出异常时不回滚借阅。

## 实现范围

业务数据存于内存，邮件与短信均为模拟调用。容器支持单线程场景下的单 public 构造器注入、singleton/prototype、初始化与单例销毁回调。AOP 通过 JDK 业务接口代理调用标注的实现方法。显式注册是两个业务的装配入口。选做扫描只处理普通 classpath 编译目录中的 `.class` 文件，复用显式注册流程。
