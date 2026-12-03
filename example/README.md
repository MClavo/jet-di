# Notification Center example

The Notification Center is a deterministic console demo of constructor injection, factory methods, qualifiers, and primary candidates. The email, Slack, and console senders all print to standard output.

## Run the demo

From the repository root, with JDK 25 available:

```bash
./gradlew :example:run
```

On Windows:

```powershell
.\gradlew.bat :example:run
```

The app prints a deployment alert through Slack using the plain-text formatter, sends a second message through the primary sender, prints JSON and Markdown, and ends with an email sender lookup.

## Follow the dependency graph

[App.java](src/main/java/io/github/mclavo/jet/example/App.java) starts the context and resolves `NotificationCenter` before running the demo. It then uses a qualifier to look up the email sender directly.

```java
JetContext context = ControlTower.run(App.class);
NotificationCenter notificationCenter = context.provide(NotificationCenter.class);
notificationCenter.runDemo();
NotificationSender emailSender = context.provide(NotificationSender.class, "email");
```

[NotificationCenter.java](src/main/java/io/github/mclavo/jet/example/notification/NotificationCenter.java) and [AlertService.java](src/main/java/io/github/mclavo/jet/example/notification/AlertService.java) are `@Singleton` beans with `@Inject` constructors. Their dependencies are selected as follows.

```text
NotificationCenter
├── AlertService
│   ├── NotificationSender named "slack"
│   └── MessageFormatter selected by @Primary (plain text)
├── NotificationSender selected by @Primary (Slack)
├── MessageFormatter named "json"
└── MessageFormatter named "markdown"
```

[NotificationHangar.java](src/main/java/io/github/mclavo/jet/example/notification/config/NotificationHangar.java) declares the producers with `@Factory` and `@Bean`. Each producer registers its declared return type, so the sender and formatter methods return `NotificationSender` and `MessageFormatter`. `@Named` distinguishes bindings of the same type. `@Primary` on `slackSender()` and `plainTextFormatter()` selects the default for unqualified requests of those types.

```java
@Bean
@Named("email")
public NotificationSender emailSender() {
    return new EmailNotificationSender();
}
```

## Try it yourself

1. Move `@Primary` from `slackSender()` to `consoleSender()` and rerun the demo. `NotificationCenter` uses the console sender for its unqualified dependency. `AlertService` still uses Slack via `@Named("slack")`.
2. Move `@Primary` from `plainTextFormatter()` to `markdownFormatter()`. The deployment alert now uses Markdown.
3. Add a sender implementation, then expose it from a `@Bean` method returning `NotificationSender` with `@Named("sms")`. Resolve it with `context.provide(NotificationSender.class, "sms")`.
4. Add an uppercase formatter, expose it from a `@Bean` method returning `MessageFormatter` with `@Named("uppercase")`, and add a constructor parameter with the same qualifier to `NotificationCenter`.
5. Remove `@Primary` from every sender method. The unqualified sender dependency fails with `MultipleBeanCandidateException`.
6. Request an unknown qualifier such as `context.provide(NotificationSender.class, "pager")`. The lookup fails with `BeanProvisionException`.

## Inspect the generated definitions

After `./gradlew :example:classes`, look under `example/build/classes/java/main` for `*JetDefinition.class` files. The list of generated providers is in `META-INF/services/io.github.mclavo.jet.context.BeanDefinition` under that same directory. To disassemble a class with the JDK, run this from the repository root:

```bash
javap -c -classpath example/build/classes/java/main 'io.github.mclavo.jet.example.notification.AlertService$JetDefinition'
```
