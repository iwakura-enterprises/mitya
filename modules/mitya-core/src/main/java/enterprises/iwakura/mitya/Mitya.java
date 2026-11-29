package enterprises.iwakura.mitya;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

import enterprises.iwakura.mitya.impl.SimpleDataHolderReader;
import lombok.Getter;
import lombok.Setter;

public class Mitya {

    protected final Map<String, Package> packages = Collections.synchronizedMap(new HashMap<>());
    protected final Map<String, Consumer<Package>> onInitializedCallbacks = Collections.synchronizedMap(new HashMap<>());

    @Setter
    @Getter
    protected DataHolderReader dataHolderReader = new SimpleDataHolderReader();

    @Getter
    @Setter
    protected ExecutorService executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

    /**
     * Registers a package, replacing the previous one with the same ID
     *
     * @param pckg Package
     * @param onInitialized Callback invoked once this package is initialized
     *
     * @return The passed package
     */
    public Package register(Package pckg, Consumer<Package> onInitialized) {
        if (pckg.getMitya() != null) {
            pckg.getMitya().packages.remove(pckg.getId());
            pckg.getMitya().onInitializedCallbacks.remove(pckg.getId());
        }

        pckg.setMitya(this);
        packages.put(pckg.getId(), pckg);

        if (onInitialized == null) {
            onInitializedCallbacks.remove(pckg.getId());
        } else {
            onInitializedCallbacks.put(pckg.getId(), onInitialized);
        }

        return pckg;
    }

    /**
     * Returns package by its name
     *
     * @param packageName Package name
     *
     * @return Optional of Package
     */
    public Optional<Package> getPackage(String packageName) {
        return Optional.ofNullable(packages.get(packageName));
    }

    /**
     * Asynchronously initializes all specified packages
     *
     * @param packages Packages
     *
     * @return CompletableFuture with specified initialized packages
     */
    public CompletableFuture<List<Package>> init(Collection<Package> packages) {
        if (packages.isEmpty()) {
            throw new IllegalArgumentException("List of packages cannot be empty");
        }

        final List<Package> loadedPackages = new ArrayList<>(packages.size());
        final List<Future<?>> futures = new ArrayList<>(packages.size());
        final CompletableFuture<List<Package>> completableFuture = new CompletableFuture<>();

        for (Package pckg : packages) {
            Future<?> future = executorService.submit(() -> {
                try {
                    for (Layer layer : pckg.getLayers().values()) {
                        layer.load();
                    }

                    synchronized (loadedPackages) {
                        if (completableFuture.isDone()) {
                            return; // already failed or cancelled
                        }

                        pckg.setInitialized(true);
                        loadedPackages.add(pckg);

                        Optional.ofNullable(onInitializedCallbacks.remove(pckg.getId()))
                            .ifPresent(it -> it.accept(pckg));

                        if (loadedPackages.size() == packages.size()) {
                            completableFuture.complete(loadedPackages);
                        }
                    }
                } catch (Throwable t) {
                    if (completableFuture.completeExceptionally(t)) {
                        // Cancel all other tasks
                        synchronized (futures) {
                            for (Future<?> f : futures) {
                                f.cancel(true);
                            }
                        }
                    }
                }
            });

            synchronized (futures) {
                futures.add(future);
            }
        }

        // Propagate external exception to running tasks
        completableFuture.whenComplete((result, error) -> {
            if (error != null) {
                synchronized (futures) {
                    futures.forEach(f -> f.cancel(true));
                }
            }
        });

        return completableFuture;
    }

    /**
     * Registers a package, replacing the previous one with the same ID
     *
     * @param pckg Package
     *
     * @return The passed package
     */
    public Package register(Package pckg) {
        return register(pckg, null);
    }

    /**
     * Registers a package, replacing the previous one with the same ID
     *
     * @param packageId Package ID
     * @param layers    Layers
     * @param serializers   Readers
     *
     * @return The created packed
     */
    public Package register(String packageId, List<Layer> layers, List<Serializer<?, ?>> serializers) {
        return register(packageId, layers, serializers, null);
    }

    /**
     * Registers a package, replacing the repvious one with the same ID
     *
     * @param packageId     Package ID
     * @param layers        Layers
     * @param serializers       Readers
     * @param onInitialized Callback invoked once this package is initialized
     *
     * @return The created packed
     */
    public Package register(
        String packageId,
        List<Layer> layers,
        List<Serializer<?, ?>> serializers,
        Consumer<Package> onInitialized
    ) {
        return register(new Package(packageId, layers, serializers), onInitialized);
    }

    /**
     * Asynchronously initializes all packages
     *
     * @return Completable future with all initialized packages, completed once all the packages are initialized
     */
    public CompletableFuture<List<Package>> init() {
        return init(packages.values());
    }

    /**
     * Asynchronously initializes specified packages
     *
     * @param pckg Package
     *
     * @return CompletableFuture with specified initialized package
     */
    public CompletableFuture<Package> init(Package pckg) {
        return init(Collections.singletonList(pckg)).thenApply(it -> it.get(0));
    }

    /**
     * Asynchronously initializes all specified packages
     *
     * @param packages Packages
     *
     * @return CompletableFuture with specified initialized packages
     */
    public CompletableFuture<List<Package>> init(Package... packages) {
        return init(Arrays.asList(packages));
    }
}
