package enterprises.iwakura.mitya.impl;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;

public class ResourcesLayer extends FileLayer {

    public ResourcesLayer(String resourcesPathPattern, ClassLoader classLoader) {
        super(
            initFileSystem(resourcesPathPattern, classLoader),
            readFilePattern(resourcesPathPattern)
        );
    }

    public ResourcesLayer(String resourcesPathPattern) {
        this(
            resourcesPathPattern,
            Thread.currentThread().getContextClassLoader()
        );
    }

    protected static Path initFileSystem(String resourcesPathPattern, ClassLoader classLoader) {
        String filePattern = readFilePattern(resourcesPathPattern);
        String path = resourcesPathPattern.substring(0, resourcesPathPattern.length() - filePattern.length());
        path = path.startsWith("/") ? path.substring(1) : path;
        if (path.equals(".")) {
            path = "";
        }


        try {
            URL url = classLoader.getResource(path);
            if (url == null) {
                throw new IllegalStateException("Resource path not found: " + path);
            }

            URI uri = url.toURI();

            if ("jar".equals(uri.getScheme())) {
                FileSystem fs;
                try {
                    // Not closed so it survives thru config reloads
                    fs = FileSystems.newFileSystem(uri, Collections.emptyMap());
                } catch (FileSystemAlreadyExistsException e) {
                    fs = FileSystems.getFileSystem(uri);
                }
                return fs.provider().getPath(uri);
            }

            return Paths.get(uri);
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException("Failed to open path " + path + " as a FileSystem", e);
        }
    }

    protected static String readFilePattern(String resourcesPathPattern) {
        if (resourcesPathPattern.contains("/")) {
            if (resourcesPathPattern.endsWith("/")) {
                throw new IllegalArgumentException("Resource path pattern cannot end with backslash");
            }

            return resourcesPathPattern.substring(resourcesPathPattern.lastIndexOf("/") + 1);
        } else {
            return resourcesPathPattern;
        }
    }
}
