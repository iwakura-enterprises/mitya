package enterprises.iwakura.mitya.impl;

import java.util.stream.Collectors;

public class SystemPropertiesLayer extends SimpleStringMapLayer {

    public static final String SYSTEM_PROPERTY_PREFIX = "mitya.";

    public SystemPropertiesLayer() {
        super(System.getProperties().stringPropertyNames()
            .stream()
            .filter(it -> it.startsWith(SYSTEM_PROPERTY_PREFIX))
            .collect(Collectors.toMap(
                k -> k.replace(SYSTEM_PROPERTY_PREFIX, "").replace(".", "_"),
                System.getProperties()::getProperty
            ))
        );
    }
}
