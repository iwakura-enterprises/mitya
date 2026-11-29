package enterprises.iwakura.mitya.impl;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import enterprises.iwakura.mitya.DataHolderReader;
import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.Value;
import enterprises.iwakura.mitya.data.ValueType;

@SuppressWarnings("unchecked")
public class SimpleDataHolderReader implements DataHolderReader {

    @Override
    public DataHolder merge(List<DataHolder> dataHolders) {
        Collections.reverse(dataHolders);
        DataHolder target = new DataHolder();

        for (DataHolder source : dataHolders) {
            deepMerge(source, target);
        }

        return target;
    }

    @Override
    public Optional<Value<?>> readValue(String path, DataHolder dataHolder) {
        String[] keys = path.split("\\.");
        int currentIndex = 0;
        DataHolder currentHolder = dataHolder;
        Value<?> currentValue;

        while (currentHolder != null && currentIndex < keys.length) {
            currentValue = currentHolder.get(keys[currentIndex]);

            if (currentValue == null) {
                return Optional.empty();
            } else if (currentValue.getValueType() == ValueType.OBJECT) {
                currentHolder = (DataHolder) currentValue.getValue();
                currentIndex++;
            } else {
                if (keys.length > currentIndex + 1) {
                    return Optional.empty();
                } else {
                    return Optional.of(currentValue);
                }
            }
        }

        return Optional.empty();
    }

    @Override
    public <T> Optional<T> readValue(String path, DataHolder dataHolder, Class<T> clazz) {
        String[] keys = path.split("\\.");
        int currentIndex = 0;
        DataHolder currentHolder = dataHolder;

        while (currentHolder != null && currentIndex < keys.length) {
            Value<?> value = currentHolder.get(keys[currentIndex]);

            if (value == null) {
                return Optional.empty();
            } else if (value.getValueType() == ValueType.OBJECT) {
                currentHolder = (DataHolder) value.getValue();
                currentIndex++;
            } else {
                return Optional.ofNullable(readValue(value, clazz));
            }
        }

        return Optional.empty();
    }

    @Override
    public Optional<DataHolder> readDataHolder(String path, DataHolder dataHolder) {
        String[] keys = path.split("\\.");
        int currentIndex = 0;
        DataHolder currentHolder = dataHolder;

        while (currentHolder != null && currentIndex < keys.length) {
            Value<?> value = currentHolder.get(keys[currentIndex]);

            if (value == null) {
                return Optional.empty();
            } else if (value.getValueType() == ValueType.OBJECT) {
                currentHolder = (DataHolder) value.getValue();
                currentIndex++;
            } else {
                throw new IllegalArgumentException("Cannot read non-object value");
            }
        }

        return Optional.ofNullable(currentHolder);
    }

    private <T> T readValue(Value<?> value, Class<T> clazz) {
        switch (value.getValueType()) {
            case STRING:
                if (String.class.equals(clazz)) {
                    return (T) value.getValue();
                }
                break;
            case NUMBER:
                if (value.getValue() instanceof Number) {
                    Number number = (Number) value.getValue();
                    Object result = null;
                    if (clazz == Double.class || clazz == double.class) result = number.doubleValue();
                    else if (clazz == Float.class || clazz == float.class) result = number.floatValue();
                    else if (clazz == Long.class || clazz == long.class) result = number.longValue();
                    else if (clazz == Integer.class || clazz == int.class) result = number.intValue();
                    else if (clazz == Short.class || clazz == short.class) result = number.shortValue();
                    else if (clazz == Byte.class || clazz == byte.class) result = number.byteValue();
                    else if (clazz == BigDecimal.class) result = new BigDecimal(number.toString());
                    else if (clazz == BigInteger.class) result = new BigDecimal(number.toString()).toBigInteger();
                    else if (clazz == Number.class) result = number;

                    if (result != null) {
                        return (T) result;
                    }
                }
                break;
            case BOOLEAN:
                if (value.getValue() instanceof Boolean && (clazz == Boolean.class || clazz == boolean.class)) {
                    return (T) value.getValue();
                }
                break;
            case LIST:
                List<Object> list = readList(value, Object.class);

                if (clazz.isInstance(list)) {
                    return (T) list;
                }
            case OBJECT:
                throw new IllegalArgumentException("Cannot read objects as primitive-esk values, please use Package#readAs()");
        }

        return null;
    }

    public <T> List<T> readList(Value<?> value, Class<T> elementClass) {
        if (value.getValueType() != ValueType.LIST || !(value.getValue() instanceof List)) {
            return null;
        }

        List<?> raw = (List<?>) value.getValue();
        List<T> result = new ArrayList<>(raw.size());

        for (Object item : raw) {
            if (item instanceof Value) {
                result.add(readValue((Value<?>) item, elementClass));
            } else {
                result.add(elementClass.cast(item));
            }
        }
        return result;
    }

    protected void deepMerge(DataHolder source, DataHolder target) {
        source.getValues().forEach((key, value) -> {
            Value<?> sourceValue = source.get(key);

            if (target.has(key)) {
                Value<?> targetValue = target.get(key);

                if (sourceValue.getValueType() == ValueType.OBJECT && targetValue.getValueType() == ValueType.OBJECT) {
                    deepMerge((DataHolder) sourceValue.getValue(), (DataHolder) targetValue.getValue());
                } else {
                    target.put(key, sourceValue);
                }
            } else {
                target.put(key, sourceValue);
            }
        });
    }
}
