# Agent Notes

## Repository layout

- This is a Gradle multi-project repository. The Java toolchain is 25.
- `core` contains the public annotations, container, registry, and exceptions under `io.github.mclavo.jet`.
- `processor` contains `io.github.mclavo.jet.JetProcessor`, registered in `processor/src/main/resources/META-INF/services/javax.annotation.processing.Processor`.
- `example` runs `io.github.mclavo.jet.example.App` through the Gradle `application` plugin. It uses `core` as an implementation dependency and `processor` on the annotation processor path.

## Build and verification

Run these commands from the repository root.

| Task | Command |
| --- | --- |
| Build and test all modules | `./gradlew build` |
| Run core tests | `./gradlew :core:test` |
| Run the core registry tests | `./gradlew :core:test --tests io.github.mclavo.jet.context.JetRegistryTest` |
| Run processor integration tests | `./gradlew :processor:test` |
| Exercise generated wiring and runtime discovery | `./gradlew :example:run` |

Use `.\gradlew.bat` on Windows. The root `build.gradle` enables JUnit Platform for Java subprojects. GitHub Actions run tests and the example, and publish `core` and `processor` on matching version tags. The Java formatter profile is in `config/formatter/java-formatter.xml`.

## Framework wiring

- The processor recognizes Jakarta Inject's `@Singleton`, `@Inject` for constructor selection, and `@Named` for qualifiers, alongside Jet's `@Factory`, `@Bean`, and `@Primary`. `@Singleton` also marks producer methods declared inside a `@Factory`.
- Injection runs through constructor and producer method parameters. `@Named` qualifies producer methods and dependency parameters. Blank names are treated as unqualified.
- Producer methods register their declared return type. The example uses interface return types so lookups for `NotificationSender` and `MessageFormatter` resolve by exact type.
- A producer method can be primary. Generated class definitions are unqualified and have `primary(false)`.
- The processor writes `.class` files and `META-INF/services/io.github.mclavo.jet.context.BeanDefinition`. `JetContext` loads definitions with `ServiceLoader` using the thread context class loader. `ControlTower.run(Class<?>)` accepts a bootstrap class that is currently unused.
- Each `BeanDefinition.apply(...)` call invokes the constructor or factory method. `JetContext` owns lazy singleton caching through `BeanEntry`.

## Change guidance

- When changing annotations or resolution behavior, check the processor, runtime, and root README together.
- After processor changes, run `./gradlew :processor:test :example:run` to verify generation, service metadata, and runtime resolution.
- Update [the Notification Center guide](example/README.md) first for example changes. Keep the root README to a short summary and link.
- Treat `build/`, `.gradle/`, IDE metadata, and generated class files as artifacts unless the task specifically concerns them.
