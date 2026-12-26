package io.github.capibr.fakedata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.capibr.core.ValidationException;
import io.github.capibr.paymentcard.CardBrand;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Paridade: spec/fake-data.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON. As
 * saídas são comparadas byte a byte: uma semente dá os mesmos dados em toda linguagem.
 */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("fake-data.json");
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static Stream<Arguments> list(String name) throws IOException {
        List<Arguments> out = new ArrayList<>();
        int i = 0;
        for (JsonElement c : spec().getAsJsonArray(name)) {
            out.add(Arguments.of(i++, c.getAsJsonObject()));
        }
        return out.stream();
    }

    static Stream<Arguments> cases() throws IOException {
        return list("cases");
    }

    static Stream<Arguments> sequences() throws IOException {
        return list("sequences");
    }

    static Stream<Arguments> errors() throws IOException {
        return list("errors");
    }

    static Stream<Arguments> random() throws IOException {
        return list("random");
    }

    /** A constante do enum cujo código é {@code code}; vazio quando o enum não tem nenhuma. */
    private static <E extends Enum<E>> Optional<E> byCode(Class<E> type, String code) {
        for (E constant : type.getEnumConstants()) {
            if (constant.toString().equals(code)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    /**
     * Chama um gerador com as opções do spec. Um valor que o enum de Java da opção não tem (um sexo
     * "X", um tipo de PIX "cnpj", uma bandeira "diners") nem pode ser passado: o tipo o rejeita, e
     * esse é o invalid_argument das outras linguagens.
     */
    private static Object call(String function, JsonObject o) {
        Long seed = o.has("seed") ? o.get("seed").getAsLong() : null;
        boolean formatted = o.has("formatted") && o.get("formatted").getAsBoolean();
        String referenceDate = o.has("referenceDate") ? o.get("referenceDate").getAsString() : null;
        String uf = o.has("uf") ? o.get("uf").getAsString() : null;
        switch (function) {
            case "person" -> {
                PersonOptions options =
                        PersonOptions.defaults()
                                .withSeed(seed)
                                .withFormatted(formatted)
                                .withReferenceDate(referenceDate)
                                .withUf(uf);
                if (o.has("sex")) {
                    options =
                            options.withSex(
                                    byCode(Sex.class, o.get("sex").getAsString())
                                            .orElseThrow(IllegalArgumentException::new));
                }
                if (o.has("minAge")) {
                    options = options.withMinAge(o.get("minAge").getAsInt());
                }
                if (o.has("maxAge")) {
                    options = options.withMaxAge(o.get("maxAge").getAsInt());
                }
                if (o.has("pix")) {
                    options =
                            options.withPix(
                                    byCode(PersonPixType.class, o.get("pix").getAsString())
                                            .orElseThrow(IllegalArgumentException::new));
                }
                return FakeData.person(options).toMap();
            }
            case "company" -> {
                return FakeData.company(
                                CompanyOptions.defaults()
                                        .withSeed(seed)
                                        .withFormatted(formatted)
                                        .withReferenceDate(referenceDate)
                                        .withUf(uf)
                                        .withAlphanumeric(
                                                o.has("alphanumeric")
                                                        && o.get("alphanumeric").getAsBoolean()))
                        .toMap();
            }
            case "vehicle" -> {
                return FakeData.vehicle(
                                VehicleOptions.defaults()
                                        .withSeed(seed)
                                        .withFormatted(formatted)
                                        .withReferenceDate(referenceDate)
                                        .withOldPlate(
                                                o.has("oldPlate")
                                                        && o.get("oldPlate").getAsBoolean()))
                        .toMap();
            }
            case "paymentCard" -> {
                PaymentCardOptions options =
                        PaymentCardOptions.defaults()
                                .withSeed(seed)
                                .withFormatted(formatted)
                                .withReferenceDate(referenceDate);
                if (o.has("brand")) {
                    options =
                            options.withBrand(
                                    byCode(CardBrand.class, o.get("brand").getAsString())
                                            .orElseThrow(IllegalArgumentException::new));
                }
                return FakeData.paymentCard(options).toMap();
            }
            default -> throw new AssertionError(function);
        }
    }

    @Test
    void isTheFakeDataSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("fake-data", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("cases").isEmpty());
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }

    @Test
    void theTablesAreTheSpecs() throws IOException {
        JsonObject tables = spec().getAsJsonObject("tables");
        assertEquals(tables.get("ufs"), GSON.toJsonTree(Tables.UFS));
        Map<String, Object> firstNames = new LinkedHashMap<>();
        firstNames.put("F", Tables.FIRST_NAMES.get(Sex.F));
        firstNames.put("M", Tables.FIRST_NAMES.get(Sex.M));
        assertEquals(tables.get("firstNames"), GSON.toJsonTree(firstNames));
        assertEquals(2, Tables.FIRST_NAMES.size());
        assertEquals(tables.get("surnames"), GSON.toJsonTree(Tables.SURNAMES));
        assertEquals(tables.get("activities"), GSON.toJsonTree(Tables.ACTIVITIES));
        assertEquals(tables.get("companySuffixes"), GSON.toJsonTree(Tables.COMPANY_SUFFIXES));
        assertEquals(tables.get("cepRanges"), GSON.toJsonTree(Tables.CEP_RANGES));
        assertEquals(
                String.join(",", tables.getAsJsonObject("cepRanges").keySet()),
                String.join(",", Tables.CEP_RANGES.keySet()));
        assertEquals(tables.get("tituloUfCodes"), GSON.toJsonTree(Tables.TITULO_UF_CODES));
        assertEquals(tables.get("emailDomains"), GSON.toJsonTree(Tables.EMAIL_DOMAINS));
        assertEquals(tables.get("fold"), GSON.toJsonTree(Tables.FOLD));
    }

    @ParameterizedTest(name = "random {0}")
    @MethodSource("random")
    void theSequenceIsMulberry32(int index, JsonObject c) {
        LongSupplier next = Seed.sequence(c.get("seed").getAsLong());
        JsonArray values = c.getAsJsonArray("values");
        for (JsonElement value : values) {
            assertEquals(value.getAsLong(), next.getAsLong());
        }
    }

    @ParameterizedTest(name = "case {0}")
    @MethodSource("cases")
    void matchesTheSpec(int index, JsonObject c) {
        assertEquals(
                c.get("output"),
                GSON.toJsonTree(
                        call(c.get("function").getAsString(), c.getAsJsonObject("options"))));
    }

    @ParameterizedTest(name = "sequence {0}")
    @MethodSource("sequences")
    void sequencesMatchTheSpec(int index, JsonObject c) {
        List<Object> outputs =
                FakeData.withSeed(
                        c.get("seed").getAsLong(),
                        () -> {
                            List<Object> out = new ArrayList<>();
                            for (JsonElement call : c.getAsJsonArray("calls")) {
                                JsonObject object = call.getAsJsonObject();
                                out.add(
                                        call(
                                                object.get("function").getAsString(),
                                                object.getAsJsonObject("options")));
                            }
                            return out;
                        });
        assertEquals(c.get("outputs"), GSON.toJsonTree(outputs));
    }

    @ParameterizedTest(name = "error {0}")
    @MethodSource("errors")
    void errorsMatchTheSpec(int index, JsonObject c) {
        String function = c.get("function").getAsString();
        JsonObject options = c.getAsJsonObject("options");
        String error = c.get("error").getAsString();
        if (error.equals("invalid_argument")) {
            assertThrows(IllegalArgumentException.class, () -> call(function, options));
        } else {
            ValidationException e =
                    assertThrows(ValidationException.class, () -> call(function, options));
            assertEquals(error, e.reason().code());
            assertEquals("fake-data", e.document());
        }
    }
}
