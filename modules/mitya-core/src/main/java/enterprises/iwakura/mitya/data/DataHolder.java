package enterprises.iwakura.mitya.data;

import java.util.LinkedHashMap;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class DataHolder {

    private final Map<String, Value<?>> values;

    public DataHolder() {
        values = new LinkedHashMap<>();
    }

    public DataHolder(String key, Value<?> value) {
        this();
        put(key, value);
    }

    public Value<?> put(String key, Value<?> value) {
        return values.put(key, value);
    }

    public Value<?> get(String key) {
        return values.get(key);
    }

    public boolean has(String key) {
        return values.get(key) != null;
    }
}
