package enterprises.iwakura.mitya;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.Tag;

import enterprises.iwakura.mitya.data.BooleanValue;
import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.ListValue;
import enterprises.iwakura.mitya.data.NumberValue;
import enterprises.iwakura.mitya.data.ObjectValue;
import enterprises.iwakura.mitya.data.StringValue;
import enterprises.iwakura.mitya.data.Value;
import lombok.RequiredArgsConstructor;

@SuppressWarnings({"rawtypes", "unchecked"})
@RequiredArgsConstructor
public class YamlSerializer implements Serializer<Object, Object> {

    public static final List<String> FILE_EXTENSIONS = Arrays.asList("yaml", "yml");

    protected final Yaml yaml;

    public YamlSerializer() {
        this.yaml = new Yaml();
    }

    @Override
    public boolean supportsFileExtension(String extension) {
        return FILE_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT));
    }

    @Override
    public String getFileExtension() {
        return "yaml";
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
        Map<String, Object> loadedYaml;

        if (input instanceof String) {
            loadedYaml = yaml.load(input.toString());
        } else {
            loadedYaml = yaml.load(yaml.dumpAs(input, Tag.MAP, DumperOptions.FlowStyle.BLOCK));
        }

        return deserialize(loadedYaml);
    }

    protected DataHolder deserialize(Map<String, Object> loadedYaml) {
        DataHolder dataHolder = new DataHolder();
        loadedYaml.forEach((key, object) -> dataHolder.put(key, deserializeObject(object)));
        return dataHolder;
    }

    protected Value deserializeObject(Object object) {
        Value value = null;

        if (object instanceof Map) {
            value = new ObjectValue(deserialize((Map<String, Object>) object));
        } else if (object instanceof List) {
            value = new ListValue();
            List objectList = (List) object;
            List<Value> values = new ArrayList<>(objectList.size());
            objectList.forEach(it -> values.add(deserializeObject(it)));
            value.setValue(values);
        } else if (object instanceof String) {
            value = new StringValue(object.toString());
        } else if (object instanceof Number) {
            value = new NumberValue((Number)object);
        } else if (object instanceof Boolean) {
            value = new BooleanValue((Boolean) object);
        }

        // Null / unknown
        if (value == null) {
            value = new ObjectValue();
        }

        return value;
    }

    @Override
    public Object serialize(DataHolder dataHolder, Class<Object> clazz) {
        Map<String, Object> backingMap = serializeAsMap(dataHolder);

        if (clazz.isInstance(backingMap)) {
            return backingMap;
        } else {
            String backingYamlString = yaml.dump(backingMap);

            if (clazz.isAssignableFrom(String.class)) {
                return backingYamlString;
            } else {
                return yaml.loadAs(backingYamlString, clazz);
            }
        }
    }

    protected Map<String, Object> serializeAsMap(DataHolder dataHolder) {
        Map<String, Object> map = new HashMap<>(dataHolder.getValues().size());
        dataHolder.getValues().forEach((key, value) -> map.put(key, serializeAsObject(value)));
        return map;
    }

    protected Object serializeAsObject(Value<?> value) {
        switch (value.getValueType()) {
            case STRING:
            case NUMBER:
            case BOOLEAN:
                return value.getValue();
            case LIST:
                List<Value<?>> values = (List<Value<?>>) value.getValue();
                List<Object> objects = new ArrayList<>(values.size());
                values.forEach(it -> objects.add(serializeAsObject(it)));
                return objects;
            case OBJECT:
                return serializeAsMap((DataHolder) value.getValue());
        }

        return null;
    }
}
