# Jet Processor

`processor` generates `BeanDefinition` implementations during compilation. Put it on the annotation processor path and use `core` as an application dependency. See the [root installation guide](../README.md#installation) for the dependency declarations.

## What gets generated

| Declaration | Generated definition |
| --- | --- |
| Concrete class or record annotated `@Singleton` | A definition whose type is the annotated class or record. |
| `@Factory` with one or more producer methods | A definition for the factory, plus one definition per declared `@Bean` or `@Singleton` method. |
| Producer method inside a `@Factory` | A definition whose type is the declared return type. An instance producer resolves its factory through `BeanProvider`. A static producer is invoked directly. |

At runtime, the registry indexes each definition under its type, its superclasses, and its direct and inherited interfaces.

`@Named` on a producer method sets the binding's qualifier. `@Named` on constructor and producer method parameters sets the qualifier for their lookups. Blank names are treated as unqualified. `@Primary` marks producer definitions as primary. Class definitions are unqualified and have `primary(false)`.

## Generation pipeline

1. `javac` discovers `io.github.mclavo.jet.JetProcessor` through `META-INF/services/javax.annotation.processing.Processor` in the processor JAR.
2. In regular processing rounds, `JetProcessor` dispatches class and factory method analysis. `SingletonDefinitionAnalyzer` and `FactoryDefinitionAnalyzer` create `BeanSpec` values with the binding type, qualifier, primary flag, and construction strategy.
3. `DefinitionBytecodeGenerator` uses the Java Class-File API to generate `.class` files in the declaring package. `DependencyEmitter` emits `BeanProvider.provide(...)` calls for the arguments. `ClassFileWriter` writes the bytecode through `Filer`.
4. In the final round, if generation succeeded and there are definitions, `ServiceMetadataWriter` writes their sorted binary names to `META-INF/services/io.github.mclavo.jet.context.BeanDefinition` in class output. At runtime, `ServiceLoader` reads that index.

Generated class names end in `$JetDefinition`. Type definitions use the bean's binary name as the prefix. Producer definitions include the factory binary name, method name, and a signature hash to distinguish overloads. Each `apply(...)` call runs the generated construction path. `JetContext` handles singleton caching.

## Validation

- Use a top-level class or a static nested class for class beans and factories with producers. The processor rejects non-static member classes because their constructors require an enclosing instance.
- If a type has one constructor, the processor selects it. If it has several, mark exactly one with `@Inject`.
- Use public, protected, or package-access constructors and producer methods. The processor rejects a private selected constructor or a private producer method.
- Use reference types for dependencies and producer return values. Primitive dependencies and primitive or `void` return types cause generation errors.
- Invalid declarations, generated name collisions, and output failures are reported as compiler errors.

Run `./gradlew :processor:test :example:run` from the repository root. The integration tests compile Java fixtures and load their generated classes. The example exercises the same pipeline through Gradle and the application runtime.
