package enterprises.iwakura.mitya.sigewine;

import java.util.function.Supplier;

import lombok.Data;

@Data
public class MityaObjectAccessor<T> {

    private final String packageName;
    private final String propertyPath;
    private final Class<T> clazz;
    private final String[] classifiers;
    private Supplier<T> instanceSupplier;

    public MityaObjectAccessor(String packageName, String propertyPath, Class<T> clazz, String... classifiers) {
        this.packageName = packageName;
        this.propertyPath = propertyPath;
        this.clazz = clazz;
        this.classifiers = classifiers;
    }

    public MityaObjectAccessor(String packageName, Class<T> clazz) {
        this(packageName, "", clazz, (String) null);
    }

    public MityaObjectAccessor(String packageName, Class<T> clazz, String... classifiers) {
        this(packageName, "", clazz, classifiers);
    }


    public T get() {
        if (instanceSupplier == null) {
            throw new IllegalStateException("Instance supplier is null");
        }

        return instanceSupplier.get();
    }
}
