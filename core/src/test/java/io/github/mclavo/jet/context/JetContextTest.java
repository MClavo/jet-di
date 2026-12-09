package io.github.mclavo.jet.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import io.github.mclavo.jet.exception.CircularDependencyException;

class JetContextTest {

    @Test
    void should_resolve_qualified_definition_when_provide_is_called_with_qualifier() throws Exception {
        // given
        JetContext context = new JetContext();
        JetRegistry registry = extractRegistry(context);
        registry.register(new TestDefinition<>(() -> "hello", String.class, Qualifier.of("en"), false));
        registry.register(new TestDefinition<>(() -> "hola", String.class, Qualifier.of("es"), false));

        // when
        String english = context.provide(String.class, Qualifier.of("en"));
        String spanish = context.provide(String.class, "es");

        // then
        assertEquals("hello", english);
        assertEquals("hola", spanish);
    }

    @Test
    void should_throw_circular_dependency_exception_when_dependency_cycle_exists() throws Exception {
        // given
        JetContext context = new JetContext();
        JetRegistry registry = extractRegistry(context);
        registry.register(new AlphaDefinition());
        registry.register(new BetaDefinition());

        // when
        CircularDependencyException exception = assertThrows(
            CircularDependencyException.class,
            () -> context.provide(Alpha.class));

        // then
        assertTrue(exception.getMessage().contains("Circular dependency detected"));
        assertTrue(exception.getMessage().contains(Alpha.class.getName()));
        assertTrue(exception.getMessage().contains(Beta.class.getName()));
    }

    @Test
    void should_cache_singleton_across_declared_type_and_supertypes() throws Exception {
        // given
        JetContext context = new JetContext();
        JetRegistry registry = extractRegistry(context);
        AtomicInteger creations = new AtomicInteger();
        registry.register(new TestDefinition<>(() -> {
            creations.incrementAndGet();
            return new SingletonBean();
        }, SingletonBean.class, Qualifier.none(), true));

        // when
        SingletonBean first = context.provide(SingletonBean.class);
        SingletonBean second = context.provide(SingletonBean.class);

        // then
        assertSame(first, second);
        assertSame(first, context.provide(Record.class));
        assertSame(first, context.provide(SingletonType.class));
        assertEquals(1, creations.get());
    }

    @Test
    void should_detect_circular_dependency_when_same_entry_is_requested_by_interface() throws Exception {
        JetContext context = new JetContext();
        AtomicInteger creations = new AtomicInteger();
        extractRegistry(context).register(new TestDefinition<>(() -> {
            creations.incrementAndGet();
            return (SingletonBean) context.provide(SingletonType.class);
        }, SingletonBean.class, Qualifier.none(), false));

        CircularDependencyException exception = assertThrows(
                CircularDependencyException.class, () -> context.provide(SingletonBean.class));

        assertTrue(exception.getMessage().contains(SingletonType.class.getName()));
        assertEquals(1, creations.get());
    }

    private JetRegistry extractRegistry(JetContext context) throws Exception {
        Field registryField = JetContext.class.getDeclaredField("registry");
        registryField.setAccessible(true);
        return (JetRegistry) registryField.get(context);
    }

    private interface SingletonType {
    }

    private record SingletonBean() implements SingletonType {
    }

    private record Alpha(Beta beta) {
    }

    private record Beta(Alpha alpha) {
    }

    private static final class AlphaDefinition implements BeanDefinition<Alpha> {
        @Override
        public Class<Alpha> type() {
            return Alpha.class;
        }

        @Override
        public Qualifier qualifier() {
            return Qualifier.none();
        }

        @Override
        public boolean primary() {
            return false;
        }

        @Override
        public Alpha apply(BeanProvider beanProvider) {
            return new Alpha(beanProvider.provide(Beta.class));
        }
    }

    private static final class BetaDefinition implements BeanDefinition<Beta> {
        @Override
        public Class<Beta> type() {
            return Beta.class;
        }

        @Override
        public Qualifier qualifier() {
            return Qualifier.none();
        }

        @Override
        public boolean primary() {
            return false;
        }

        @Override
        public Beta apply(BeanProvider beanProvider) {
            return new Beta(beanProvider.provide(Alpha.class));
        }
    }

     private static final class TestDefinition<T> implements BeanDefinition<T> {
        private final Supplier<T> factory;
        private final Class<T> type;
        private final Qualifier qualifier;
        private final boolean primary;


        private TestDefinition(Supplier<T> factory, Class<T> type, Qualifier qualifier, boolean isPrimary) {
            this.factory = factory;
            this.type = type;
            this.qualifier = qualifier;
            this.primary = isPrimary;
        }

        @Override
        public T apply(BeanProvider beanProvider) {
            return factory.get();
        }

        @Override
        public boolean primary() {
            return primary;
        }

        @Override
        public Qualifier qualifier() {
            return qualifier;
        }

        @Override
        public Class<T> type() {
            return type;
        }
    }
}
