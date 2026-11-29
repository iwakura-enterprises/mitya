package enterprises.iwakura.mitya;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import enterprises.iwakura.mitya.gson.JsonObjectSerializer;
import enterprises.iwakura.mitya.impl.FileLayer;
import enterprises.iwakura.mitya.impl.SimpleDataHolderReader;
import enterprises.iwakura.mitya.impl.SimpleObjectInstanceSerializer;
import enterprises.iwakura.mitya.sigewine.MityaObjectAccessor;
import enterprises.iwakura.mitya.sigewine.MityaSigewineExtension;
import enterprises.iwakura.sigewine.core.BeanDefinition;
import enterprises.iwakura.sigewine.core.Sigewine;
import enterprises.iwakura.sigewine.core.annotations.Bean;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

@SuppressWarnings("deprecation")
public class MityaSigewineTest {

    @TempDir
    private Path tempDir;

    @Test
    @SneakyThrows
    public void testSigewineExtension() {
        Files.write(tempDir.resolve("file_local.json"), "{ \"status\": \"abcd\", \"number\": 42 }".getBytes(StandardCharsets.UTF_8));
        Files.write(tempDir.resolve("file_cloud.json"), "{ \"status\": \"okay\" }".getBytes(StandardCharsets.UTF_8));
        Files.write(tempDir.resolve("file.json"), "{ \"heavenlyPrinciples\": true }".getBytes(StandardCharsets.UTF_8));

        var mitya = new Mitya();
        var pckg = mitya.register(
            "file",
            Arrays.asList(new FileLayer(tempDir, "file")),
            Arrays.asList(new JsonObjectSerializer(), new SimpleObjectInstanceSerializer())
        );
        mitya.init().join();

        var sigewine = new Sigewine();
        sigewine.addExtension(new MityaSigewineExtension());
        sigewine.registerBean(BeanDefinition.of(Mitya.class), mitya);
        sigewine.scan(MityaSigewineTest.class);

        var realityInstance = sigewine.inject(Reality.class);

        var teyvat = realityInstance.getTeyvatAccessor().get();

        assertEquals(42, teyvat.getNumber().intValue());
        assertEquals("okay", teyvat.getStatus());
        assertTrue(teyvat.isHeavenlyPrinciples());
    }

    @Data
    @Bean
    @NoArgsConstructor
    public static class Reality {

        @Bean
        private final MityaObjectAccessor<Teyvat> teyvatAccessor = new MityaObjectAccessor<>("file", Teyvat.class, "cloud", "local");

    }

    @Data
    public static class Teyvat {

        private String status;
        private Number number;
        private boolean heavenlyPrinciples;

    }
}
