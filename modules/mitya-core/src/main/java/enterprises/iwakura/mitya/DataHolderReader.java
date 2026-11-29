package enterprises.iwakura.mitya;

import java.util.List;
import java.util.Optional;

import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.Value;

public interface DataHolderReader {

    DataHolder merge(List<DataHolder> dataHolders);

    <T> Optional<Value<?>> readValue(String path, DataHolder dataHolder);

    <T> Optional<T> readValue(String path, DataHolder dataHolder, Class<T> clazz);

    Optional<DataHolder> readDataHolder(String path, DataHolder dataHolder);

}
