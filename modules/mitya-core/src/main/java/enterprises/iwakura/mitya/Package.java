package enterprises.iwakura.mitya;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import enterprises.iwakura.mitya.data.DataHolder;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public final class Package {

    private final String id;
    private final Map<Class<? extends Layer>, Layer> layers;
    private final Map<Class<? extends Serializer<?, ?>>, Serializer<?, ?>> serializers;

    private final List<String> defaultClassifiers = Collections.synchronizedList(new ArrayList<>());

    @Setter(AccessLevel.PACKAGE)
    private boolean initialized = false;

    @Getter
    @Setter(AccessLevel.PACKAGE)
    private Mitya mitya;

    public Package(String id, List<Layer> layers, List<Serializer<?, ?>> serializers) {
        this.id = id;
        this.layers = layers.stream()
            .peek(it -> it.setPckg(this))
            .collect(Collectors.toMap(
                Layer::getClass,
                Function.identity(),
                (a, b) -> { throw new IllegalArgumentException("Duplicate layer " + a.getClass().getName()); },
                LinkedHashMap::new
            ));
        //noinspection unchecked
        this.serializers = serializers.stream()
            .collect(Collectors.toMap(
                k -> (Class<? extends Serializer<?, ?>>) k.getClass(),
                Function.identity(),
                (a, b) -> { throw new IllegalArgumentException("Duplicate serializer " + a.getClass().getName()); },
                LinkedHashMap::new
            ));
    }

    /**
     * Determines if package is initialized
     *
     * @return True if yes, false otherwise
     */
    boolean isInitialized() {
        return initialized && mitya != null;
    }

    /**
     * Initializes current package if not already
     */
    void init() {
        if (isInitialized()) {
            return;
        }

        if (mitya == null) {
            throw new IllegalStateException("This package is not registered within Mitya instance");
        }

        // Block current thread
        mitya.init(this).join();
    }

    /**
     * Returns instance of the specified layer class within this package. If this package is not initialized,
     * it will be initialized before returning the layer, blocking the current thread.
     *
     * @param layerClass Layer class
     * @param <T>        Layer type
     *
     * @return Never null instance of the layer
     *
     * @throws IllegalArgumentException if the specified layer class is not present in this package
     */
    public <T extends Layer> T getLayer(Class<T> layerClass) {
        init();

        //noinspection unchecked
        T layer = (T) layers.get(layerClass);

        if (layer == null) {
            throw new IllegalArgumentException(String.format("Layer class %s is not registered in this package", layerClass.getSimpleName()));
        } else {
            return layer;
        }
    }

    public <T extends Serializer<?, ?>> T getSerializer(Class<T> serializerClass) {
        //noinspection unchecked
        T serializer = (T) serializers.get(serializerClass);

        if (serializer == null) {
            throw new IllegalArgumentException(String.format("Serializer class %s is not registered in this package", serializerClass.getSimpleName()));
        } else {
            return serializer;
        }
    }

    public Serializer<?, ?> getSerializerForFileExtension(String fileExtension, Class<?> inputClass) {
        return serializers.values().stream()
            .filter(it -> it.supportsFileExtension(fileExtension) && it.supportsInput(inputClass))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(String.format("Could not find serializer capable of processing file extension %s with input class %s", fileExtension, inputClass.getSimpleName())));
    }

    public Serializer<?, ?> getSerializerForOutput(Class<?> outputClass) {
        return serializers.values().stream()
            .filter(it -> it.supportsOutput(outputClass))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(String.format("Found no serializer that supports output class %s", outputClass.getSimpleName())));
    }

    public <T> T readAs(String propertyPath, Class<T> clazz, String... classifiers) {
        DataHolder dataHolder = getDataHolder(classifiers);

        if (propertyPath != null && !propertyPath.isEmpty()) {
            Optional<DataHolder> nestedDataHolder = mitya.getDataHolderReader().readDataHolder(propertyPath, dataHolder);

            if (!nestedDataHolder.isPresent()) {
                return null;
            } else {
                dataHolder = nestedDataHolder.get();
            }
        }

        if (clazz == DataHolder.class) {
            //noinspection unchecked
            return (T) dataHolder;
        }

        //noinspection rawtypes
        Serializer serializer = getSerializerForOutput(clazz);
        //noinspection unchecked
        return (T) serializer.serialize(dataHolder, clazz);
    }

    public <T> T readAs(Class<T> clazz, String... classifiers) {
        return readAs("", clazz, classifiers);
    }


    public <T> Optional<T> readValue(String propertyPath, Class<T> clazz, String... classifiers) {
        return mitya.getDataHolderReader().readValue(propertyPath, getDataHolder(classifiers), clazz);
    }


    /**
     * Sets default classifiers for this package
     *
     * @param classifiers Classifiers, null to clear
     */
    public void setDefaultClassifiers(String... classifiers) {
        synchronized (defaultClassifiers) {
            defaultClassifiers.clear();
            if (classifiers != null) {
                defaultClassifiers.addAll(Arrays.asList(classifiers));
            }
        }
    }

    private DataHolder getDataHolder(String... classifiers) {
        Collection<String> specifiedClassifiers = getEffectiveClassifiers(classifiers);

        List<Map<String, DataHolder>> classifierDataHolders = new ArrayList<>();

        layers.forEach((layerClass, layer) ->
            classifierDataHolders.add(layer.getDataHoldersByClassifiers(specifiedClassifiers))
        );

        Collections.reverse(classifierDataHolders);

        List<DataHolder> finalDataHolders = new ArrayList<>();

        for (Map<String, DataHolder> classifierDataHolder : classifierDataHolders) {
            List<DataHolder> dataHolders = new ArrayList<>();

            if (specifiedClassifiers.isEmpty()) {
                Optional.ofNullable(classifierDataHolder.get(null)).ifPresent(dataHolders::add);

                if (dataHolders.isEmpty()) {
                    // Fallback to all other data holders
                    classifierDataHolder.forEach((classifier, dataHolder) -> {
                        if (classifier != null) {
                            dataHolders.add(dataHolder);
                        }
                    });
                }
            } else {
                for (String classifier : specifiedClassifiers) {
                    Optional.ofNullable(classifierDataHolder.get(classifier)).ifPresent(dataHolders::add);
                }
            }

            finalDataHolders.add(mitya.getDataHolderReader().merge(dataHolders));
        }

        return mitya.getDataHolderReader().merge(finalDataHolders);
    }

    public Collection<String> getEffectiveClassifiers(String[] classifiers) {
        LinkedHashSet<String> finalClassifiers = new LinkedHashSet<>();

        finalClassifiers.add(null);
        finalClassifiers.addAll(defaultClassifiers);

        if (classifiers != null) {
            finalClassifiers.addAll(Arrays.asList(classifiers));
        }

        return finalClassifiers;
    }
}
