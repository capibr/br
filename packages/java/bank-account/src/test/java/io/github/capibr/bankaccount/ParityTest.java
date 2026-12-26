package io.github.capibr.bankaccount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Paridade: spec/bank-account.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON.
 */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("bank-account.json");
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    static Stream<Arguments> cases() throws IOException {
        List<Arguments> out = new ArrayList<>();
        int i = 0;
        for (JsonElement c : spec().getAsJsonArray("cases")) {
            out.add(Arguments.of(i++, c.getAsJsonObject()));
        }
        return out.stream();
    }

    @Test
    void isTheBankAccountSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("bank-account", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("cases").isEmpty());
        assertEquals(spec.get("supportedBanks"), GSON.toJsonTree(BankAccount.supportedBanks()));
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }

    @ParameterizedTest(name = "case {0}")
    @MethodSource("cases")
    void matchesTheSpec(int index, JsonObject c) {
        JsonPrimitive bank = c.getAsJsonPrimitive("bank");
        String branch = c.get("branch").getAsString();
        String account = c.get("account").getAsString();
        BankAccountResult result =
                bank.isNumber()
                        ? BankAccount.validate(bank.getAsInt(), branch, account)
                        : BankAccount.validate(bank.getAsString(), branch, account);
        BranchAndAccount formatted =
                bank.isNumber()
                        ? BankAccount.format(bank.getAsInt(), branch, account)
                        : BankAccount.format(bank.getAsString(), branch, account);
        boolean valid =
                bank.isNumber()
                        ? BankAccount.isValid(bank.getAsInt(), branch, account)
                        : BankAccount.isValid(bank.getAsString(), branch, account);

        assertEquals(c.get("valid").getAsBoolean(), result.valid(), "valid");
        assertEquals(c.get("valid").getAsBoolean(), valid, "isValid");
        assertEquals(
                c.has("reason") ? c.get("reason").getAsString() : null,
                result.reason() == null ? null : result.reason().code(),
                "reason");
        assertEquals(
                c.has("field") ? c.get("field").getAsString() : null,
                result.field() == null ? null : result.field().code(),
                "field");
        Map<String, Object> normalized = new LinkedHashMap<>();
        normalized.put("bank", result.bank());
        normalized.put("branch", result.branch());
        normalized.put("account", result.account());
        assertEquals(c.get("normalized"), GSON.toJsonTree(normalized), "normalized");
        assertEquals(c.get("formatted"), GSON.toJsonTree(formatted.toMap()), "formatted");
        assertEquals(
                c.get("normalized").getAsJsonObject().get("branch").getAsString(),
                BankAccount.strip(branch));
    }
}
