package enterprises.iwakura.mitya.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Map;

import enterprises.iwakura.mitya.Layer;
import enterprises.iwakura.mitya.data.BooleanValue;
import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.ListValue;
import enterprises.iwakura.mitya.data.NumberValue;
import enterprises.iwakura.mitya.data.ObjectValue;
import enterprises.iwakura.mitya.data.StringValue;
import enterprises.iwakura.mitya.data.Value;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SimpleStringMapLayer extends Layer {

    private final Map<String, String> map;

    @Override
    protected void loadInto(Map<String, DataHolder> dataHolders) throws IOException {
        DataHolder dataHolder = new DataHolder();
        String packagePrefix = pckg.getId() + "__";

        map.forEach((key, value) -> {
            // e.g. TEST, TEST_OBJECT_NAME_OKAY, module__test -> module package only
            String processedKey = key;
            if (key.contains("__")) {
                if (!key.startsWith(packagePrefix)) {
                    // Ignore keys with __ that don't start with the package's ID
                    return;
                }

                processedKey = key.substring(packagePrefix.length());
            }

            String[] attributeNames = processedKey.split("_");

            if (attributeNames.length == 1) {
                // simple level 0 value
                dataHolder.put(attributeNames[0], guessValue(value));
            } else {
                // Nested object: walk down the path, reusing objects created by earlier keys
                // so that e.g. A_B and A_C both end up under the same A object
                DataHolder currentHolder = dataHolder;
                for (int x = 0; x < attributeNames.length - 1; x++) {
                    currentHolder = getOrCreateNestedHolder(currentHolder, attributeNames[x]);
                }

                currentHolder.put(attributeNames[attributeNames.length - 1], guessValue(value));
            }
        });

        // Always use null default classifier
        dataHolders.put(null, dataHolder);
    }

    private static DataHolder getOrCreateNestedHolder(DataHolder parent, String key) {
        Value<?> existing = parent.get(key);
        ObjectValue objectValue;

        if (existing instanceof ObjectValue) {
            objectValue = (ObjectValue) existing;
        } else {
            objectValue = new ObjectValue();
            parent.put(key, objectValue);
        }

        if (objectValue.getValue() == null) {
            objectValue.setValue(new DataHolder());
        }

        return objectValue.getValue();
    }

    protected Value<?> guessValue(String value) {
        if (value == null) {
            return new ObjectValue();
        }

        if (value.startsWith("\"") && value.endsWith("\"")) {
            // Definitely a string
            return new StringValue(value.substring(1, value.length() - 1));
        } else if (value.startsWith("[") && value.endsWith("]")) {
            // Definitely a list, guess each value recursively
            ListValue listValue = new ListValue(new ArrayList<>());

            String rawArray = value.substring(1, value.length() - 1);
            if (rawArray.trim().isEmpty()) {
                return listValue;
            }

            String[] arrayValues = rawArray.split(",");
            for (String arrayValue : arrayValues) {
                listValue.getValue().add(guessValue(arrayValue.trim()));
            }

            return listValue;
        } else if (value.matches("[-+]?\\d*\\.?\\d+([eE][-+]?\\d+)?")) {
            // Number
            return new NumberValue(new BigDecimal(value));
        } else if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
            // Boolean
            return new BooleanValue(value.equalsIgnoreCase("true"));
        } else {
            // Fallback to string
            return new StringValue(value);
        }
    }
}
