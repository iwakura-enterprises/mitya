package enterprises.iwakura.mitya.gson;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import enterprises.iwakura.mitya.Serializer;
import enterprises.iwakura.mitya.data.BooleanValue;
import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.ListValue;
import enterprises.iwakura.mitya.data.NumberValue;
import enterprises.iwakura.mitya.data.ObjectValue;
import enterprises.iwakura.mitya.data.StringValue;
import enterprises.iwakura.mitya.data.Value;

@SuppressWarnings({"rawtypes", "unchecked"})
public class JsonObjectSerializer implements Serializer<String, JsonObject> {

    @Override
    public boolean supportsFileExtension(String extension) {
        return "json".equalsIgnoreCase(extension);
    }

    @Override
    public String getFileExtension() {
        return "json";
    }

    @Override
    public boolean supportsInput(Class<?> clazz) {
        return String.class.equals(clazz);
    }

    @Override
    public boolean supportsOutput(Class<?> clazz) {
        return JsonObject.class.equals(clazz);
    }

    @Override
    public JsonObject serialize(DataHolder dataHolder, Class<JsonObject> clazz) {
        JsonObject jsonObject = new JsonObject();
        dataHolder.getValues().forEach((key, value) -> jsonObject.add(key, serialize(value)));
        return jsonObject;
    }

    public JsonObject serialize(DataHolder dataHolder) {
        return serialize(dataHolder, JsonObject.class);
    }

    @Override
    public DataHolder deserialize(String input) {
        return (DataHolder) deserialize(JsonParser.parseString(input)).getValue();
    }

    protected Value deserialize(JsonElement element) {
        Value value = null;

        if (element.isJsonPrimitive()) {
            JsonPrimitive primitiveValue = (JsonPrimitive) element;
            if (primitiveValue.isString()) {
                value = new StringValue();
                value.setValue(primitiveValue.getAsString());
            } else if (primitiveValue.isNumber()) {
                value = new NumberValue();
                value.setValue(primitiveValue.getAsNumber());
            } else if (primitiveValue.isBoolean()) {
                value = new BooleanValue();
                value.setValue(primitiveValue.getAsBoolean());
            }
        } else if (element.isJsonArray()) {
            JsonArray jsonArray = (JsonArray) element;
            value = new ListValue();

            List<Value> values = new ArrayList<>(jsonArray.size());
            jsonArray.forEach(it -> values.add(deserialize(it)));
            value.setValue(values);
        } else if (element.isJsonObject()) {
            DataHolder dataHolder = new DataHolder();
            value = new ObjectValue();

            element.getAsJsonObject()
                .asMap()
                .forEach((key, jsonValue) -> dataHolder.getValues().put(key, deserialize(jsonValue)));

            value.setValue(dataHolder);
        }

        // Null / unknown
        if (value == null) {
            value = new ObjectValue();
        }

        return value;
    }

    protected JsonElement serialize(Value<?> value) {
        if (value.getValue() == null) {
            return JsonNull.INSTANCE;
        }

        switch (value.getValueType()) {
            case STRING:
                return new JsonPrimitive((String) value.getValue());
            case NUMBER:
                return new JsonPrimitive((Number) value.getValue());
            case BOOLEAN:
                return new JsonPrimitive((Boolean) value.getValue());
            case LIST:
                List<Value<?>> values = (List<Value<?>>) value.getValue();
                JsonArray array = new JsonArray(values.size());
                for (Value<?> configValue : values) {
                    array.add(serialize(configValue));
                }
                return array;
            case OBJECT:
                return serialize((DataHolder) value.getValue(), JsonObject.class);
        }

        return null;
    }
}
