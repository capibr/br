/*
 * Writes the data tables of the Java packages from the JSON files the TypeScript, PHP and Python
 * packages generate theirs from, so that every language keeps one source of truth:
 *
 *   packages/js/feriados/scripts/regras.json -> feriados/.../Rules.java
 *   packages/js/ddd/scripts/codigos-nacionais.json -> ddd/.../Codes.java
 *   packages/js/telefone/scripts/codigos-utilidade-publica.json -> telefone/.../ShortCodes.java
 *
 * Run it from packages/java with `java scripts/GenerateTables.java` (JDK 17+, no dependencies),
 * then `mvn spotless:apply` and review the diff. The tests of each package compare the generated
 * table with its JSON file.
 */

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class GenerateTables {
    private GenerateTables() {}

    public static void main(String[] args) throws IOException {
        Path java = Path.of("").toAbsolutePath();
        Path js = java.resolveSibling("js");
        feriados(js.resolve("feriados/scripts/regras.json"), java.resolve("feriados/src/main/java/io/github/capibr/feriados/Rules.java"));
        ddd(js.resolve("ddd/scripts/codigos-nacionais.json"), java.resolve("ddd/src/main/java/io/github/capibr/ddd/Codes.java"));
        telefone(js.resolve("telefone/scripts/codigos-utilidade-publica.json"), java.resolve("telefone/src/main/java/io/github/capibr/telefone/ShortCodes.java"));
    }

    @SuppressWarnings("unchecked")
    private static void feriados(Path source, Path target) throws IOException {
        Map<String, Object> data = (Map<String, Object>) read(source);
        List<Object> rules = (List<Object>) data.get("rules");
        Set<String> urls = new LinkedHashSet<>();
        StringBuilder rows = new StringBuilder();
        for (Object item : rules) {
            Map<String, Object> rule = (Map<String, Object>) item;
            urls.add((String) rule.get("url"));
            rows.append("                    new Rule(")
                    .append(quote(rule.get("id"))).append(", ")
                    .append(quote(rule.get("name"))).append(", ")
                    .append("HolidayType.").append(((String) rule.get("type")).toUpperCase(java.util.Locale.ROOT)).append(", ")
                    .append(quote(rule.get("uf"))).append(", ")
                    .append(number(rule.get("month"), "0")).append(", ")
                    .append(number(rule.get("day"), "0")).append(", ")
                    .append(number(rule.get("easter"), "null")).append(", ")
                    .append(number(rule.get("since"), "0")).append(", ")
                    .append(quote(rule.get("law"))).append("),\n");
        }
        StringBuilder header = new StringBuilder();
        for (String url : urls) {
            header.append("// - ").append(url).append('\n');
        }
        write(target, """
                // GENERATED FILE, do not edit: run `java scripts/GenerateTables.java` from packages/java.
                // Source: packages/js/feriados/scripts/regras.json, read from these official pages on %s:
                %s

                package io.github.capibr.feriados;

                import java.util.List;

                /** The holiday rules (internal), in the order of regras.json. */
                final class Rules {
                    /** Every rule: a fixed day of the year, or a day counted from Easter Sunday. */
                    static final List<Rule> RULES =
                            List.of(
                %s            );

                    private Rules() {}
                }
                """.formatted(data.get("retrieved"), header.toString().stripTrailing(), trimLastComma(rows)));
    }

    @SuppressWarnings("unchecked")
    private static void ddd(Path source, Path target) throws IOException {
        Map<String, Object> data = (Map<String, Object>) read(source);
        StringBuilder header = new StringBuilder();
        for (Object url : (List<Object>) data.get("sources")) {
            header.append("//   ").append(url).append('\n');
        }
        StringBuilder rows = new StringBuilder();
        for (Object item : (List<Object>) data.get("codes")) {
            Map<String, Object> code = (Map<String, Object>) item;
            rows.append("                    new DddInfo(")
                    .append(quote(code.get("ddd"))).append(", ")
                    .append(quote(code.get("uf"))).append(", ")
                    .append(list((List<Object>) code.get("ufs"))).append(", ")
                    .append(list((List<Object>) code.get("cities"))).append("),\n");
        }
        write(target, """
                // GENERATED FILE, do not edit: run `java scripts/GenerateTables.java` from packages/java.
                // Source: packages/js/ddd/scripts/codigos-nacionais.json (Anatel, Plano Geral de Códigos
                // Nacionais and Áreas Locais), read on %s at:
                %s

                package io.github.capibr.ddd;

                import java.util.List;

                /** Every Código Nacional in force, in ascending order (internal). */
                final class Codes {
                    static final List<DddInfo> CODES =
                            List.of(
                %s            );

                    private Codes() {}
                }
                """.formatted(data.get("retrieved"), header.toString().stripTrailing(), trimLastComma(rows)));
    }

    @SuppressWarnings("unchecked")
    private static void telefone(Path source, Path target) throws IOException {
        Map<String, Object> data = (Map<String, Object>) read(source);
        StringBuilder rows = new StringBuilder();
        for (Object item : (List<Object>) data.get("codes")) {
            Map<String, Object> code = (Map<String, Object>) item;
            rows.append("        codes.put(")
                    .append(quote(code.get("code"))).append(", TelefoneType.")
                    .append(((String) code.get("type")).toUpperCase(java.util.Locale.ROOT)).append(");\n");
        }
        write(target, """
                // GENERATED FILE, do not edit: run `java scripts/GenerateTables.java` from packages/java.
                // Source: packages/js/telefone/scripts/codigos-utilidade-publica.json (Anatel, Serviços de
                // Utilidade Pública e de Emergência), read on %s at:
                //   %s

                package io.github.capibr.telefone;

                import java.util.Collections;
                import java.util.LinkedHashMap;
                import java.util.Map;

                /** Every designated short code and its kind, in ascending order (internal). */
                final class ShortCodes {
                    static final Map<String, TelefoneType> SHORT_CODES = codes();

                    private ShortCodes() {}

                    private static Map<String, TelefoneType> codes() {
                        Map<String, TelefoneType> codes = new LinkedHashMap<>();
                %s        return Collections.unmodifiableMap(codes);
                    }
                }
                """.formatted(data.get("retrieved"), data.get("source"), rows));
    }

    private static String trimLastComma(StringBuilder rows) {
        String text = rows.toString();
        int comma = text.lastIndexOf(",\n");
        return comma < 0 ? text : text.substring(0, comma) + "\n";
    }

    private static String list(List<Object> values) {
        List<String> quoted = new ArrayList<>();
        for (Object value : values) {
            quoted.add(quote(value));
        }
        return "List.of(" + String.join(", ", quoted) + ")";
    }

    private static String number(Object value, String absent) {
        return value == null ? absent : String.valueOf(((Number) value).longValue());
    }

    private static String quote(Object value) {
        if (value == null) {
            return "null";
        }
        StringBuilder out = new StringBuilder("\"");
        for (char c : ((String) value).toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c < 0x20) {
                out.append(String.format("\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private static void write(Path target, String text) throws IOException {
        Files.createDirectories(target.getParent());
        Files.writeString(target, text, StandardCharsets.UTF_8);
        System.out.println("wrote " + target);
    }

    private static Object read(Path file) throws IOException {
        return new Json(Files.readString(file, StandardCharsets.UTF_8)).value();
    }

    /** A small JSON reader: objects keep their key order, numbers come as Long or Double. */
    private static final class Json {
        private final String text;
        private int at;

        Json(String text) {
            this.text = text;
        }

        Object value() {
            space();
            char c = text.charAt(at);
            if (c == '{') {
                Map<String, Object> map = new LinkedHashMap<>();
                at++;
                space();
                if (text.charAt(at) == '}') {
                    at++;
                    return map;
                }
                while (true) {
                    space();
                    String key = string();
                    space();
                    expect(':');
                    map.put(key, value());
                    space();
                    if (text.charAt(at++) == '}') {
                        return map;
                    }
                }
            }
            if (c == '[') {
                List<Object> list = new ArrayList<>();
                at++;
                space();
                if (text.charAt(at) == ']') {
                    at++;
                    return list;
                }
                while (true) {
                    list.add(value());
                    space();
                    if (text.charAt(at++) == ']') {
                        return list;
                    }
                }
            }
            if (c == '"') {
                return string();
            }
            if (text.startsWith("null", at)) {
                at += 4;
                return null;
            }
            if (text.startsWith("true", at)) {
                at += 4;
                return true;
            }
            if (text.startsWith("false", at)) {
                at += 5;
                return false;
            }
            int start = at;
            while (at < text.length() && "+-0123456789.eE".indexOf(text.charAt(at)) >= 0) {
                at++;
            }
            String number = text.substring(start, at);
            return number.matches("-?[0-9]+") ? (Object) Long.valueOf(number) : Double.valueOf(number);
        }

        private String string() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (true) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return out.toString();
                }
                if (c == '\\') {
                    char e = text.charAt(at++);
                    switch (e) {
                        case 'n' -> out.append('\n');
                        case 't' -> out.append('\t');
                        case 'r' -> out.append('\r');
                        case 'b' -> out.append('\b');
                        case 'f' -> out.append('\f');
                        case 'u' -> {
                            out.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                            at += 4;
                        }
                        default -> out.append(e);
                    }
                } else {
                    out.append(c);
                }
            }
        }

        private void expect(char c) {
            if (text.charAt(at++) != c) {
                throw new IllegalStateException("expected " + c + " at " + (at - 1));
            }
        }

        private void space() {
            while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
                at++;
            }
        }
    }
}
