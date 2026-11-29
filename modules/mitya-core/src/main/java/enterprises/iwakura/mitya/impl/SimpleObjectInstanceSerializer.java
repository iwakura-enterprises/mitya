package enterprises.iwakura.mitya.impl;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import enterprises.iwakura.mitya.Serializer;
import enterprises.iwakura.mitya.data.BooleanValue;
import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.ListValue;
import enterprises.iwakura.mitya.data.NumberValue;
import enterprises.iwakura.mitya.data.ObjectValue;
import enterprises.iwakura.mitya.data.StringValue;
import enterprises.iwakura.mitya.data.Value;
import lombok.SneakyThrows;

@SuppressWarnings({"rawtypes", "unchecked"})
public class SimpleObjectInstanceSerializer implements Serializer<Object, Object> {

    @Override
    public boolean supportsFileExtension(String extension) {
        return false;
    }

    @Override
    public String getFileExtension() {
        return null;
    }

    @Override
    public boolean supportsInput(Class<?> clazz) {
        return true;
    }

    @Override
    public boolean supportsOutput(Class<?> clazz) {
        return true;
    }

    @Override
    public DataHolder deserialize(Object input) {
        return toDataHolder(input.getClass(), input, new HashSet<>());
    }

    @Override
    public Object serialize(DataHolder dataHolder, Class<Object> clazz) {
        return fromDataHolder(clazz, dataHolder);
    }

    private DataHolder toDataHolder(Class<?> type, Object instance, Set<Class<?>> visiting) {
        DataHolder dataHolder = new DataHolder();

        visiting.add(type);
        for (Field field : type.getDeclaredFields()) {
            if (isIgnored(field)) {
                continue;
            }
            dataHolder.put(readName(field), readField(field, instance, visiting));
        }
        visiting.remove(type);

        return dataHolder;
    }

    @SneakyThrows
    private Value<?> readField(Field field, Object instance, Set<Class<?>> visiting) {
        field.setAccessible(true);
        Object fieldInstance = instance != null ? field.get(instance) : null;
        return toValue(fieldInstance, field.getType(), visiting);
    }

    private Value<?> toValue(Object instance, Class<?> declaredType, Set<Class<?>> visiting) {
        Class<?> type = instance != null ? instance.getClass() : declaredType;

        if (type == Boolean.class || type == boolean.class) {
            return BooleanValue.builder().value((Boolean) instance).build();
        } else if (Number.class.isAssignableFrom(type) || (type.isPrimitive() && type != char.class)) {
            return NumberValue.builder().value((Number) instance).build();
        } else if (CharSequence.class.isAssignableFrom(type) || type == Character.class
            || type == char.class || type.isEnum() || instance instanceof Enum) {
            String string = instance instanceof Enum ? ((Enum<?>) instance).name()
                : instance != null ? instance.toString() : null;
            return StringValue.builder().value(string).build();
        } else if (Collection.class.isAssignableFrom(type)) {
            List<Value<?>> values = null;
            if (instance != null) {
                Collection<?> collection = (Collection<?>) instance;
                values = new ArrayList<>(collection.size());
                for (Object element : collection) {
                    if (element != null) {
                        values.add(toValue(element, element.getClass(), visiting));
                    }
                }
            }
            return ListValue.builder().value(values).build();
        }

        // Null objects still get a holder describing their fields, unless the type can't be introspected
        boolean introspectable = instance != null || (!type.isInterface() && !type.isArray()
            && !Modifier.isAbstract(type.getModifiers()) && !type.getName().startsWith("java.")
            && !visiting.contains(type));
        DataHolder holder = introspectable ? toDataHolder(type, instance, visiting) : null;

        return ObjectValue.builder().value(holder).build();
    }

    @SneakyThrows
    private Object fromDataHolder(Class<?> type, DataHolder dataHolder) {
        Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object instance = constructor.newInstance();

        for (Field field : type.getDeclaredFields()) {
            if (isIgnored(field)) {
                continue;
            }
            field.setAccessible(true);

            Value<?> value = findValue(dataHolder, field);
            if (value == null) {
                continue;
            }

            Object converted = fromValue(value, field.getType(), field.getGenericType());
            if (converted != null) {
                field.set(instance, converted);
            }
        }

        return instance;
    }

    // Exact name wins over alternatives
    private Value<?> findValue(DataHolder dataHolder, Field field) {
        Value<?> value = dataHolder.get(readName(field));
        if (value != null) {
            return value;
        }

        MityaField annotation = field.getAnnotation(MityaField.class);
        if (annotation != null) {
            for (String alternative : annotation.alternative()) {
                value = dataHolder.get(alternative);
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }

    @SneakyThrows
    private Object fromValue(Value<?> value, Class<?> type, Type genericType) {
        Object raw = value.getValue();
        if (raw == null) {
            return null;
        }

        if (!(raw instanceof Collection) && !(raw instanceof DataHolder)
            && type.isAssignableFrom(raw.getClass())) {
            return raw; // String, Boolean, same-typed Number, or Object/Number fields
        }

        if (type == boolean.class || type == Boolean.class) {
            return raw instanceof Boolean ? raw : Boolean.parseBoolean(raw.toString());
        } else if (type == char.class || type == Character.class) {
            String string = raw.toString();
            return string.isEmpty() ? null : string.charAt(0);
        } else if (type == String.class) {
            return raw.toString();
        } else if (Number.class.isAssignableFrom(type) || (type.isPrimitive() && type != void.class)) {
            return convertNumber(raw, type);
        } else if (type.isEnum()) {
            return Enum.valueOf((Class) type, raw.toString());
        } else if (Collection.class.isAssignableFrom(type) && raw instanceof Collection) {
            Type elementGeneric = Object.class;
            if (genericType instanceof ParameterizedType) {
                elementGeneric = ((ParameterizedType) genericType).getActualTypeArguments()[0];
            }
            Class<?> elementType = Object.class;
            if (elementGeneric instanceof Class) {
                elementType = (Class<?>) elementGeneric;
            } else if (elementGeneric instanceof ParameterizedType) {
                elementType = (Class<?>) ((ParameterizedType) elementGeneric).getRawType();
            }

            Collection<?> rawCollection = (Collection<?>) raw;
            Collection<Object> collection = createCollection(type, rawCollection.size());
            for (Object element : rawCollection) {
                Object converted = fromValue((Value<?>) element, elementType, elementGeneric);
                if (converted != null) {
                    collection.add(converted);
                }
            }
            return collection;
        } else if (raw instanceof DataHolder) {
            return fromDataHolder(type, (DataHolder) raw);
        }

        return null;
    }

    private Object convertNumber(Object raw, Class<?> type) {
        Number number = raw instanceof Number ? (Number) raw : new BigDecimal(raw.toString());

        if (type == int.class || type == Integer.class) {
            return number.intValue();
        } else if (type == long.class || type == Long.class) {
            return number.longValue();
        } else if (type == double.class || type == Double.class) {
            return number.doubleValue();
        } else if (type == float.class || type == Float.class) {
            return number.floatValue();
        } else if (type == short.class || type == Short.class) {
            return number.shortValue();
        } else if (type == byte.class || type == Byte.class) {
            return number.byteValue();
        } else if (type == BigDecimal.class) {
            return new BigDecimal(number.toString());
        } else if (type == BigInteger.class) {
            return new BigDecimal(number.toString()).toBigInteger();
        }
        return null;
    }

    @SneakyThrows
    private Collection<Object> createCollection(Class<?> type, int size) {
        if (!type.isInterface() && !Modifier.isAbstract(type.getModifiers())) {
            return (Collection<Object>) type.getDeclaredConstructor().newInstance();
        }
        if (Set.class.isAssignableFrom(type)) {
            return new LinkedHashSet<>(size);
        }
        if (Queue.class.isAssignableFrom(type)) {
            return new LinkedList<>();
        }
        return new ArrayList<>(size);
    }

    private boolean isIgnored(Field field) {
        return Modifier.isStatic(field.getModifiers()) || field.isSynthetic();
    }

    private String readName(Field field) {
        MityaField annotation = field.getAnnotation(MityaField.class);
        return annotation != null ? annotation.name() : field.getName();
    }

    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface MityaField {

        String name();

        String[] alternative() default {};
    }
}