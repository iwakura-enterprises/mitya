package enterprises.iwakura.mitya.impl;

import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PropertiesLayer extends SimpleStringMapLayer {

    public PropertiesLayer(Properties properties) {
        super(properties.stringPropertyNames().stream().collect(Collectors.toMap(Function.identity(), properties::getProperty)));
    }
}
