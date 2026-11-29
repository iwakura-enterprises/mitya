package enterprises.iwakura.mitya.sigewine;

import java.util.Collection;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.function.Supplier;

import enterprises.iwakura.mitya.Mitya;
import enterprises.iwakura.sigewine.core.BeanDefinition;
import enterprises.iwakura.sigewine.core.Sigewine;
import enterprises.iwakura.sigewine.core.annotations.Bean;
import enterprises.iwakura.sigewine.core.extension.SigewineExtension;
import enterprises.iwakura.sigewine.core.utils.ReflectionUtil;
import lombok.SneakyThrows;

public class MityaSigewineExtension extends SigewineExtension {

    public static final int PRIORITY = 500;

    private final Mitya mitya;

    public MityaSigewineExtension(Mitya mitya, int priority) {
        super(priority);
        this.mitya = mitya;
    }

    public MityaSigewineExtension() {
        this(null, PRIORITY);
    }

    @SneakyThrows
    @Override
    public void processBeans(Sigewine sigewine) {
        for (Entry<BeanDefinition, Object> beanEntry : sigewine.getSingletonBeans().entrySet()) {
            var beanDefinition = beanEntry.getKey();
            var bean = Optional.ofNullable(sigewine.getProxiedOriginalBeans().get(beanDefinition))
                .orElse(beanEntry.getValue());

            var declaredFields = ReflectionUtil.getAllFields(bean.getClass());

            for (var field : declaredFields) {
                var annotationPresent = field.isAnnotationPresent(Bean.class);
                var isCollection = Collection.class.isAssignableFrom(field.getType());
                var isMityaObjectAccessor = MityaObjectAccessor.class.isAssignableFrom(field.getType());

                if (annotationPresent && !isCollection && isMityaObjectAccessor) {
                    var wasAccessible = field.canAccess(bean);
                    field.setAccessible(true);
                    var mityaObjectAccessor = (MityaObjectAccessor<?>) field.get(bean);
                    field.setAccessible(wasAccessible);

                    if (mityaObjectAccessor == null) {
                        throw new IllegalArgumentException("Field %s of MityaObjectAccessor in class %s must not be null if annotated with @Bean".formatted(
                            field.getName(), bean.getClass()
                        ));
                    }

                    //noinspection rawtypes,unchecked
                    mityaObjectAccessor.setInstanceSupplier((Supplier)() -> {
                        var effectiveMitya = mitya != null ? mitya : sigewine.inject(Mitya.class);
                        var propertyPath = mityaObjectAccessor.getPropertyPath() == null ? "" : mityaObjectAccessor.getPropertyPath();
                        return effectiveMitya.getPackage(mityaObjectAccessor.getPackageName())
                            .map(pckg -> pckg.readAs(propertyPath, mityaObjectAccessor.getClazz(), mityaObjectAccessor.getClassifiers()))
                            .orElseThrow(() -> new IllegalStateException("Could not find package %s in Mitya instance %s".formatted(
                                mityaObjectAccessor.getPackageName(), effectiveMitya.toString()
                            )));
                    });
                }
            }
        }
    }

    @Override
    public Object processCreatedBeanInstance(Object beanInstance, BeanDefinition beanDefinition, Sigewine sigewine) {
        return beanInstance;
    }
}
