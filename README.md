# Jet DI

Jet DI is a small Java dependency injection framework. It generates bean definitions at compile time with Java's Class-File API and discovers them at runtime through `ServiceLoader`. The project explores how constructor injection, factory methods, qualifiers, and lazy singleton resolution work in a small container.

[![Build and Test](https://github.com/mclavo/jet-di/actions/workflows/build-and-test.yml/badge.svg)](https://github.com/mclavo/jet-di/actions/workflows/build-and-test.yml)
[![Publish to Maven Central](https://github.com/mclavo/jet-di/actions/workflows/publish-to-maven-central.yml/badge.svg)](https://github.com/mclavo/jet-di/actions/workflows/publish-to-maven-central.yml)

## Run the example

From the repository root with JDK 25 available, run `./gradlew :example:run` (`.\gradlew.bat :example:run` on Windows). The [Notification Center guide](example/README.md) walks through the dependency graph, qualified lookups, and generated class files.

## Installation

Use JDK 25 for compilation and runtime. Add `jet-core` to the application's dependencies and configure `jet-processor` on the compiler's annotation processor path. The snippets use version `0.5.3` from [gradle.properties](gradle.properties).

### Gradle

```groovy
repositories {
    mavenCentral()
}

dependencies {
    implementation 'io.github.mclavo:jet-core:0.5.3'
    annotationProcessor 'io.github.mclavo:jet-processor:0.5.3'
}
```

### Maven

For Maven 3, add `jet-core` under `<dependencies>` and configure the annotation processor in the compiler plugin.

```xml
<dependencies>
    <dependency>
        <groupId>io.github.mclavo</groupId>
        <artifactId>jet-core</artifactId>
        <version>0.5.3</version>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <version>3.14.0</version>
            <configuration>
                <release>25</release>
                <annotationProcessorPaths>
                    <path>
                        <groupId>io.github.mclavo</groupId>
                        <artifactId>jet-processor</artifactId>
                        <version>0.5.3</version>
                    </path>
                </annotationProcessorPaths>
            </configuration>
        </plugin>
    </plugins>
</build>
```

## Declaring and resolving beans

| Annotation | Role |
| --- | --- |
| `jakarta.inject.Singleton` | Registers a concrete class or record. It can also mark a producer method inside a `@Factory`. |
| `jakarta.inject.Inject` | Selects the constructor when a bean class or factory has multiple constructors. Jet uses the sole constructor automatically when there is only one. |
| `jakarta.inject.Named` | Sets the qualifier on a producer method or a constructor or producer parameter. Blank names are treated as unqualified. |
| `io.github.mclavo.jet.annotation.Factory` | Marks a class or record that groups producer methods. A factory with producers also receives its own definition. |
| `io.github.mclavo.jet.annotation.Bean` | Marks a producer method declared inside a `@Factory`. The method's declared return type defines the bean's type. |
| `io.github.mclavo.jet.annotation.Primary` | Gives a producer priority when choosing among multiple matching candidates. |

Start a context with `ControlTower.run(App.class)` and request a bean with `context.provide(MyService.class)`. Jet registers each bean under its declared type, its superclasses, and its direct and inherited interfaces. An unqualified request considers every candidate registered for the requested type. A named lookup such as `context.provide(MyService.class, "default")` filters by qualifier first. Jet returns a sole candidate or a unique primary. Missing and ambiguous lookups raise `BeanProvisionException` and `MultipleBeanCandidateException`, respectively.

The processor writes definition classes and `META-INF/services/io.github.mclavo.jet.context.BeanDefinition` to the compilation output. `JetContext` loads these providers using the thread context class loader. The class passed to `ControlTower.run(...)` is currently unused. Each context creates bean instances on demand, reuses them on later lookups, and reports circular dependencies via `CircularDependencyException`.

Jet currently supports constructor and factory method parameter injection, with singleton lifecycle per context. Use reference types for injected parameters and producer return values. Field injection, injection methods on existing instances, prototype scopes, and lifecycle callbacks are outside the current implementation.

Use the annotations in the table for new beans. The older `@Jet`, `@Intake`, and `@Fuel` annotations are still present in `core`, and the current processor uses the Jakarta Inject annotations for those roles. `@JETMISSION` is optional metadata. `@Altitude`, `@Afterburner`, and `@Ignition` currently have no effect on generation or resolution.

## Repository layout

| Module | Purpose |
| --- | --- |
| [`core`](core/README.md) | Public annotations, runtime API, registry, and resolution rules. |
| [`processor`](processor/README.md) | Annotation analysis, bytecode generation, and service metadata. |
| [`example`](example/README.md) | Runnable Notification Center demo using the local projects. |

## Local development

The repository includes the Gradle wrapper and configures a Java 25 toolchain. Run the following from the repository root. On Windows, use `.\gradlew.bat` in place of `./gradlew`.

```bash
./gradlew build
./gradlew :core:test :processor:test
./gradlew :example:run
```

The root build enables JUnit Platform. Core tests cover runtime lookup and caching. Processor integration tests compile fixture sources and load their generated definitions. The example places `project(':processor')` on `annotationProcessor` and uses `project(':core')` as an implementation dependency.

## Roadmap

- Prototype bean scopes.
- Assignable-type lookup with explicit ambiguity rules.
- Primary candidate support for class beans.

## License

[MIT](LICENSE)
