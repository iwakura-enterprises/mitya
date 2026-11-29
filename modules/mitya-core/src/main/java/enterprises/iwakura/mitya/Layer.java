package enterprises.iwakura.mitya;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import enterprises.iwakura.mitya.data.DataHolder;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

public abstract class Layer {

    /**
     * Data holders for specific classifiers, null key for no classifier
     */
    protected final Map<String, DataHolder> dataHolders = new LinkedHashMap<>();

    @Getter(AccessLevel.PACKAGE)
    @Setter(AccessLevel.PACKAGE)
    protected Package pckg;

    /**
     * Synchronously loads everything there's to load for the current layers, incl. all classifiers
     */
    public void load() throws IOException {
        loadInto(dataHolders);
    }

    protected abstract void loadInto(Map<String, DataHolder> dataHolders) throws IOException;

    public Map<String, DataHolder> getDataHoldersByClassifiers(Collection<String> specifiedClassifiers) {
        if (specifiedClassifiers.isEmpty()) {
            return dataHolders;
        } else {
            Map<String, DataHolder> map = new HashMap<>();
            dataHolders.forEach((classifier, dataHolder) -> {
                if (specifiedClassifiers.contains(classifier)) {
                    map.put(classifier, dataHolder);
                }
            });
            return map;
        }
    }
}
