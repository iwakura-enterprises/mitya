package enterprises.iwakura.mitya.gson;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import enterprises.iwakura.mitya.Serializer;
import enterprises.iwakura.mitya.data.DataHolder;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GsonClassSerializer implements Serializer<Object, Object> {

    protected static final JsonObjectSerializer JSON_OBJECT_SERIALIZER = new JsonObjectSerializer();

    protected final Gson gson;

    public GsonClassSerializer() {
        this.gson = new Gson();
    }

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
        return true;
    }

    @Override
    public boolean supportsOutput(Class<?> clazz) {
        return true;
    }

    @Override
    public DataHolder deserialize(Object input) {
        if (input instanceof String || input instanceof JsonObject) {
            return JSON_OBJECT_SERIALIZER.deserialize(input.toString());
        } else {
            return JSON_OBJECT_SERIALIZER.deserialize(gson.toJson(input));
        }
    }

    @Override
    public Object serialize(DataHolder dataHolder, Class<Object> clazz) {
        JsonObject serializedDataHolder = JSON_OBJECT_SERIALIZER.serialize(dataHolder, JsonObject.class);

        if (clazz.isAssignableFrom(String.class) || clazz.isAssignableFrom(JsonObject.class)) {
            return gson.toJson(serializedDataHolder);
        } else {
            return gson.fromJson(serializedDataHolder, clazz);
        }
    }
}
