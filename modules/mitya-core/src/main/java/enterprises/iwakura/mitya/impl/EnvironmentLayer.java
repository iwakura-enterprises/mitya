package enterprises.iwakura.mitya.impl;

import java.util.Map.Entry;
import java.util.stream.Collectors;

public class EnvironmentLayer extends SimpleStringMapLayer {

    public static final String ENVIRONMENTAL_VARIABLE_NAME_PREFIX = "MITYA_";

    public EnvironmentLayer() {
        super(System.getenv().entrySet().stream()
            .filter(e -> e.getKey().startsWith(ENVIRONMENTAL_VARIABLE_NAME_PREFIX))
            .collect(Collectors.toMap(
                e -> e.getKey().substring(ENVIRONMENTAL_VARIABLE_NAME_PREFIX.length()),
                Entry::getValue
            )));
    }
}
