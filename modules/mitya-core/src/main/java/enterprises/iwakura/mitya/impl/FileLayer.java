package enterprises.iwakura.mitya.impl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import enterprises.iwakura.mitya.Layer;
import enterprises.iwakura.mitya.Serializer;
import enterprises.iwakura.mitya.data.DataHolder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@RequiredArgsConstructor
public class FileLayer extends Layer {

    public static final String CLASSIFIER_DELIMITER = "_";

    protected final Path directory;
    protected final String filePattern;

    @Override
    protected void loadInto(Map<String, DataHolder> dataHolders) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            List<Path> filteredFiles = files.filter(it -> {
                    String fileName = it.getFileName().toString();
                    return fileName.startsWith(filePattern)
                        && fileName.contains(".")
                        && !fileName.endsWith(".");
                }
            ).collect(Collectors.toList());

            for (Path file : filteredFiles) {
                String fileName = file.getFileName().toString();
                String fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1);
                String classifier = fileName.replace(filePattern, "") // clear file pattern
                    .replace(CLASSIFIER_DELIMITER, "") // Clear delimiter
                    .replace("." + fileExtension, ""); // Clear file extension

                if (classifier.isEmpty()) {
                    classifier = null; // Null classifier
                }

                dataHolders.put(classifier, loadFromFile(file));
            }
        }
    }

    protected DataHolder loadFromFile(Path file) throws IOException {
        String fileName = file.getFileName().toString();
        String fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1);
        //noinspection unchecked
        Serializer<String, ?> serializer = (Serializer<String, ?>) pckg.getSerializerForFileExtension(fileExtension, String.class);
        return serializer.deserialize(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    /**
     * Copies data holders from specified layers with classifiers, merges them together with the file on the filesystem
     * targeted by the current {@link FileLayer} and saves it. Always retains file system fields. If classifiers are
     * specified, the output file always uses the first classifiers, otherwise uses no classifier.
     *
     * @param layerClasses    Layer classes
     * @param serializerClass Serializer class, must support output of String
     * @param classifiers     Optional classifiers. First one is used for the resulting file
     *
     * @return The dataholder that was serialized onto the file
     *
     * @throws IOException IOException
     */
    public DataHolder copyDefaultsFrom(
        List<Class<? extends Layer>> layerClasses,
        Class<? extends Serializer<?, ?>> serializerClass,
        String... classifiers
    ) throws IOException {

        List<Layer> layers = layerClasses.stream()
            .map(it -> pckg.getLayer(it))
            .collect(Collectors.toList());
        //noinspection rawtypes
        Serializer serializer = pckg.getSerializer(serializerClass);

        //noinspection unchecked
        if (!serializer.supportsOutput(String.class)) {
            throw new IllegalArgumentException(String.format("Serializer %s does not support output of String!", serializerClass.getSimpleName()));
        }

        Collection<String> effectiveClassifiers = pckg.getEffectiveClassifiers(classifiers);

        String outputClassifier = "";

        if (classifiers != null && classifiers.length != 0) {
            outputClassifier = classifiers[0];
        }

        Path file = directory.resolve(filePattern + (outputClassifier.isEmpty() ? "" : "_" + outputClassifier) + "."
            + serializer.getFileExtension());

        List<DataHolder> dataHolders = layers.stream()
            .map(it -> it.getDataHoldersByClassifiers(effectiveClassifiers).values())
            .flatMap(Collection::stream)
            .collect(Collectors.toList());

        if (Files.exists(file)) {
            // Add loaded DataHolder as last so it always
            // holds existing values
            dataHolders.add(0, loadFromFile(file));
        }

        DataHolder mergedDataHolder = pckg.getMitya().getDataHolderReader().merge(dataHolders);

        //noinspection unchecked
        String serializedDataHolder = (String) serializer.serialize(mergedDataHolder, String.class);
        Files.write(file, serializedDataHolder.getBytes(StandardCharsets.UTF_8));
        return mergedDataHolder;
    }
}
