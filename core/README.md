# Jet Core

`core` contains the public injection API and runtime. It exposes Jakarta Inject for `@Singleton`, `@Inject`, and `@Named`, and provides Jet's `@Factory`, `@Bean`, and `@Primary` annotations.

| Package | Contents |
| --- | --- |
| `io.github.mclavo.jet.annotation` | Jet annotations for declaring factories, producers, and primary candidates. |
| `io.github.mclavo.jet.context` | Bootstrap and lookup API, provider and definition contracts, qualifiers, and the registry. |
| `io.github.mclavo.jet.exception` | Framework exceptions for failures such as unresolved or ambiguous dependencies and circular references. |

## Bootstrap and lookup

`ControlTower.run(Class<?>)` creates a `JetContext`, which loads `BeanDefinition` providers with `ServiceLoader` using the thread context class loader. The bootstrap class is currently unused. Keep the generated definitions and their `META-INF/services/io.github.mclavo.jet.context.BeanDefinition` resource on the runtime classpath.

`JetContext.provide(...)` looks up the requested `Class<?>`. The registry indexes each bean under its own type, every superclass, and every direct or inherited interface. For a factory method, the hierarchy starts at its declared return type. Every reference-type bean is also indexed under `Object`. The lookup can take a `String` or a `Qualifier`. `Qualifier.of(...)` turns null or blank strings into `Qualifier.none()` and preserves nonblank strings as supplied.

| Request | Candidates considered |
| --- | --- |
| `provide(type)` or `provide(type, Qualifier.none())` | All entries registered for the type, including named entries. |
| `provide(type, "name")` or `provide(type, Qualifier.of("name"))` | Entries registered for the requested type with the matching qualifier. |

A single candidate wins. If several remain, exactly one must be primary. Multiple candidates without a unique primary raise `MultipleBeanCandidateException`. An empty result raises `BeanProvisionException`. The registry allows multiple registrations for a type and qualifier and checks ambiguity during lookup.

## Instance lifecycle

`JetContext` creates each bean on first use and caches it in the same `BeanEntry` for all its registered types within that context. Initialization is synchronized on the entry. A thread-local stack tracks active entries and reports circular dependencies with their resolution path.

A generated `BeanDefinition` exposes `type()`, `qualifier()`, `primary()`, and `apply(BeanProvider)`. Each direct call to `apply(...)` invokes the constructor or factory method again. `JetContext` handles caching for container lookups.

Run `./gradlew :core:test` from the repository root to verify registry selection, singleton caching, and cycle detection. See the [processor guide](../processor/README.md) for how definitions are generated.
