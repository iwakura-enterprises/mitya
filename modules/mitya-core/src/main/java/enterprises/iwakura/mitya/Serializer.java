package enterprises.iwakura.mitya;

import enterprises.iwakura.mitya.data.DataHolder;

public interface Serializer<I, O> {

    boolean supportsFileExtension(String extension);

    String getFileExtension();

    boolean supportsInput(Class<?> clazz);

    boolean supportsOutput(Class<?> clazz);

    DataHolder deserialize(I input);

    O serialize(DataHolder dataHolder, Class<O> clazz);

}
