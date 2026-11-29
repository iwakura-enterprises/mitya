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

        map.forEach((key, value) -> {
            // e.g. TEST, TEST_OBJECT_NAME_OKAY
            String[] attributeNames = key.split("_");

            if (attributeNames.length == 1) {
                // simple level 0 value
                dataHolder.put(attributeNames[0], guessValue(value));
            } else {
                // Nested object
                ObjectValue objectValue = new ObjectValue();

                // Create nested object values
                ObjectValue currentValue = objectValue;
                for (int x = 1; x < attributeNames.length; x++) {
                    if (x + 1 == attributeNames.length) {
                        // last value, guess it
                        currentValue.setValue(new DataHolder(attributeNames[x], guessValue(value)));
                    } else {
                        ObjectValue nestedObjectValue = new ObjectValue();
                        currentValue.setValue(new DataHolder(attributeNames[x], nestedObjectValue));
                        currentValue = nestedObjectValue;
                    }
                }

                // Use the first attribute for the root key for the nested object
                dataHolder.put(attributeNames[0], objectValue);
            }
        });

        // Always use null default classifier
        dataHolders.put(null, dataHolder);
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
