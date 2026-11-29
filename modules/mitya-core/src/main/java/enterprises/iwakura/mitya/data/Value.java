package enterprises.iwakura.mitya.data;

public abstract class Value<T> {

    public abstract ValueType getValueType();

    public abstract T getValue();

    public abstract void setValue(T value);
}
