package enterprises.iwakura.mitya;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

import enterprises.iwakura.mitya.MityaTest.SomeObject.Some.Testing;
import enterprises.iwakura.mitya.gson.GsonClassSerializer;
import enterprises.iwakura.mitya.gson.JsonObjectSerializer;
import enterprises.iwakura.mitya.impl.EnvironmentLayer;
import enterprises.iwakura.mitya.impl.ResourcesLayer;
import enterprises.iwakura.mitya.impl.FileLayer;
import enterprises.iwakura.mitya.impl.SystemPropertiesLayer;
import lombok.Data;
import lombok.SneakyThrows;

public class MityaTest {

    @TempDir
    private Path tempDir;

    @Test
    public void test() {
        /*
        var mitya = new Mitya();

        var databasePackage = mitya.register("database", Arrays.asList(
            new EnvironemntLayer(),
            new JvmArgumentsLayer(),
            new FileLayer(new GsonSerializer(gson)),
            new ResourcesLayer("configs/"),
            new CelestiaLayer(new CelestiaServerConfiguration())
        ), Arrays.asList(
            new JsonObjectReader(),
            new SimpleClassReader(),
            // Or...
            new GsonClassReader(gson) // transforms intermediate format into JSON and reads it with GSON
        ), pckg -> {
            // After init hook?
            // e.g. pckg.getLayer(FileLayer.class).copyDefaultsFrom(ResorucesLayer.class, CelestiaLayer.class);
        });

        // Přednačte všechny configuraky a jejich layers
        // CompletableFuture<Void>
        mitya.init();

        // Optional: Cachne getne vsechny layers, aby to nenacitali pri prvnim realnym nacteni
        // CompletableFuture<???????> - package? ale načtený?
        var loadedDatabasePackage = mitya.init(databasePackage, ...);

        // Allows to get layer by class, invoke method on it
        // E.g. FileLayer will have the ability to copy default values from n layers that will be
        // gotten from the package (e.g. default config to file system)
        loadedDatabasePackage.getLayer(FileLayer.class).copyDefaultsFrom(ResorucesLayer.class, CelestiaLayer.class);

        // Since Database does not extend JsonObject, invokes ClassReader to deserialize it into a class
        // Prefers _prod classifier, fallbacks to no classifier
        var databaseInstance = loadedDatabasePackage.read(Database.class, "prod");

        // Reads specifically one property from the package
        // Prefers _prod, _local and then no classifier
        var databaseUrl = loadedDatabasePackage.readProperty("url", "prod", "local");

        // Default that will be read
        loadedDatabasePackage.setDefaultClassifiers("prod", "local");
         */
    }

    @SneakyThrows
    @Test
    public void testFileLayer() {
        Files.write(tempDir.resolve("file_local.json"), "{ \"test\": \"abcd\", \"number\": 42 }".getBytes(StandardCharsets.UTF_8));
        Files.write(tempDir.resolve("file_cloud.json"), "{ \"test\": \"okay\" }".getBytes(StandardCharsets.UTF_8));

        var fileLayer = new FileLayer(tempDir, "file_");
        var serializer = new JsonObjectSerializer();

        Package pckg = new Package(
            "test",
            Arrays.asList(fileLayer),
            Arrays.asList(serializer)
        );

        fileLayer.load();
        int x = 0;
    }

    @SneakyThrows
    @Test
    public void testMitya() {
        Files.write(tempDir.resolve("file_local.json"), "{ \"test\": \"abcd\", \"number\": 42 }".getBytes(StandardCharsets.UTF_8));
        Files.write(tempDir.resolve("file_cloud.json"), "{ \"test\": \"okay\" }".getBytes(StandardCharsets.UTF_8));
        Files.write(tempDir.resolve("file.json"), "{ \"xd\": \"default\" }".getBytes(StandardCharsets.UTF_8));

        var systemPropLayer = new SystemPropertiesLayer();
        var envLayer = new EnvironmentLayer();
        var resourcesLayer = new ResourcesLayer("testing/resources/application");
        var fileLayer = new FileLayer(tempDir, "file");
        var jsonSerializer = new JsonObjectSerializer();
        var yamlSerializer = new YamlSerializer();

        var mitya = new Mitya();
        var pckg = mitya.register(
            "file",
            Arrays.asList(envLayer, systemPropLayer, fileLayer, resourcesLayer),
            Arrays.asList(/*yamlSerializer,*/ jsonSerializer, new GsonClassSerializer())
        );
        mitya.init().join();

        var dataHolder = pckg.getLayer(FileLayer.class).copyDefaultsFrom(List.of(
            ResourcesLayer.class
        ), GsonClassSerializer.class, "local");

        var jsonObject = pckg.readAs(JsonObject.class, "local");
        var someObject = pckg.readAs(SomeObject.class, "local");
        Testing testing = pckg.readAs("some.testing", Testing.class);
        pckg.readValue("ssl.enabled", Boolean.class);
        int x = 0;
    }

    @Data
    public static class SomeObject {
        /*
        {
  "someTestingValue" : {
    "hellYeah" : [ "okayy nice", "super", 3827, true ]
  },
  "some" : {
    "testing" : {
      "value" : "test"
    }
  },
  "test" : "abcd",
  "number" : 42,
  "xd" : "super",
  "nice" : "okay",
  "resourcesConfig" : 1337
}
         */

        private String test;
        private Number number;
        private String xd;
        private String nice;
        private Number resourcesConfig;
        private SomeTestingClass someTestingValue;
        private Some some;

        @Data
        public static class SomeTestingClass {

            private List<String> hellYeah;
        }

        @Data
        public static class Some {

            private Testing testing;

            @Data
            public static class Testing {

                private String value;
            }
        }
    }
}
