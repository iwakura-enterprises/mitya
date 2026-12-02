package enterprises.iwakura.mitya;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

import enterprises.iwakura.mitya.MityaTest.SomeObject.Some.Testing;
import enterprises.iwakura.mitya.data.DataHolder;
import enterprises.iwakura.mitya.data.ListValue;
import enterprises.iwakura.mitya.data.ObjectValue;
import enterprises.iwakura.mitya.data.Value;
import enterprises.iwakura.mitya.gson.GsonClassSerializer;
import enterprises.iwakura.mitya.gson.JsonObjectSerializer;
import enterprises.iwakura.mitya.impl.EnvironmentLayer;
import enterprises.iwakura.mitya.impl.ResourcesLayer;
import enterprises.iwakura.mitya.impl.FileLayer;
import enterprises.iwakura.mitya.impl.SimpleStringMapLayer;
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

    private static DataHolder load(Map<String, String> map) throws Exception {
        return load("test", map);
    }

    private static DataHolder load(String packageId, Map<String, String> map) throws Exception {
        SimpleStringMapLayer layer = new SimpleStringMapLayer(map);
        new Package(packageId, List.of(layer), List.of());
        layer.load();
        return layer.getDataHoldersByClassifiers(Collections.<String>emptyList()).get(null);
    }

    private static DataHolder object(DataHolder parent, String key) {
        Value<?> value = parent.get(key);
        assertInstanceOf(ObjectValue.class, value, "expected object under " + key);
        return ((ObjectValue) value).getValue();
    }

    @Test
    public void siblingFieldsUnderSameParentAreMerged() throws Exception {
        Map<String, String> map = new HashMap<>();
        map.put("shardManager_light", "true");
        map.put("shardManager_totalShards", "4");
        map.put("shardManager_nested_a", "1");
        map.put("shardManager_nested_b", "2");
        map.put("top", "value");

        DataHolder root = load(map);
        DataHolder shardManager = object(root, "shardManager");

        assertEquals(true, shardManager.get("light").getValue());
        assertEquals(new BigDecimal("4"), shardManager.get("totalShards").getValue());

        DataHolder nested = object(shardManager, "nested");
        assertEquals(new BigDecimal("1"), nested.get("a").getValue());
        assertEquals(new BigDecimal("2"), nested.get("b").getValue());

        assertEquals("value", root.get("top").getValue());
    }

    @Test
    public void packagePrefixedKeysOnlyGoToTheirPackage() throws Exception {
        Map<String, String> map = new HashMap<>();
        map.put("discord__token", "\"discord-token\"");
        map.put("some_api__token", "\"api-token\"");
        map.put("discordbot__token", "\"other\"");
        map.put("discord__shardManager_light", "true");
        map.put("global", "1");

        DataHolder discord = load("discord", map);
        assertEquals("discord-token", discord.get("token").getValue());
        assertEquals(true, object(discord, "shardManager").get("light").getValue());
        assertEquals(new BigDecimal("1"), discord.get("global").getValue());
        assertFalse(discord.has("discordbot"));
        assertFalse(discord.has("some"));

        DataHolder someApi = load("some_api", map);
        assertEquals("api-token", someApi.get("token").getValue());
        assertFalse(someApi.has("shardManager"));
        assertEquals(new BigDecimal("1"), someApi.get("global").getValue());
    }

    @Test
    public void emptyBracketsGiveEmptyList() throws Exception {
        Map<String, String> map = new HashMap<>();
        map.put("empty", "[]");
        map.put("blank", "[  ]");
        map.put("filled", "[1, \"a\"]");

        DataHolder root = load(map);

        assertTrue(((ListValue) root.get("empty")).getValue().isEmpty());
        assertTrue(((ListValue) root.get("blank")).getValue().isEmpty());
        assertEquals(2, ((ListValue) root.get("filled")).getValue().size());
    }
}
