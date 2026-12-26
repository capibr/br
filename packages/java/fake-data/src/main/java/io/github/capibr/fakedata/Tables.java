package io.github.capibr.fakedata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabelas de dados do gerador (internas). As mesmas tabelas ficam no {@code tables.ts} de
 * TypeScript, no {@code Tables.php} de PHP e no {@code _tables.py} de Python, e no {@code
 * spec/fake-data.json} ({@code tables}): os testes de paridade de toda linguagem as comparam, já
 * que um sorteio com semente só dá o mesmo resultado em toda linguagem quando as listas coincidem.
 *
 * <p>Os nomes são uma lista curta de nomes brasileiros comuns escolhidos para dados de teste: são
 * ilustrativos, não estatísticos, e não trazem frequência.
 */
final class Tables {
    /** As 27 unidades federativas, em ordem alfabética (a ordem de um sorteio). */
    static final List<String> UFS =
            List.of(
                    "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT",
                    "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
                    "TO");

    /** Nomes por sexo. */
    static final Map<Sex, List<String>> FIRST_NAMES =
            Map.of(
                    Sex.F,
                    List.of(
                            "Maria",
                            "Ana",
                            "Juliana",
                            "Fernanda",
                            "Patrícia",
                            "Aline",
                            "Camila",
                            "Amanda",
                            "Bruna",
                            "Jéssica",
                            "Letícia",
                            "Júlia",
                            "Luciana",
                            "Vanessa",
                            "Mariana",
                            "Gabriela",
                            "Beatriz",
                            "Larissa",
                            "Débora",
                            "Carla",
                            "Renata",
                            "Sandra",
                            "Cláudia",
                            "Adriana",
                            "Simone",
                            "Daniela",
                            "Raquel",
                            "Tatiane",
                            "Natália",
                            "Bianca",
                            "Laura",
                            "Isabela",
                            "Sofia",
                            "Helena",
                            "Valentina",
                            "Lúcia",
                            "Rosana",
                            "Priscila",
                            "Cristina",
                            "Viviane"),
                    Sex.M,
                    List.of(
                            "José",
                            "João",
                            "Antônio",
                            "Francisco",
                            "Carlos",
                            "Paulo",
                            "Pedro",
                            "Lucas",
                            "Luiz",
                            "Marcos",
                            "Gabriel",
                            "Rafael",
                            "Daniel",
                            "Marcelo",
                            "Bruno",
                            "Eduardo",
                            "Felipe",
                            "Rodrigo",
                            "Gustavo",
                            "Fernando",
                            "Fábio",
                            "Leonardo",
                            "Thiago",
                            "Mateus",
                            "Diego",
                            "Vinícius",
                            "Leandro",
                            "Ricardo",
                            "André",
                            "Sérgio",
                            "Roberto",
                            "Márcio",
                            "Alexandre",
                            "Renato",
                            "Guilherme",
                            "Henrique",
                            "Arthur",
                            "Miguel",
                            "Davi",
                            "Samuel"));

    /** Sobrenomes. */
    static final List<String> SURNAMES =
            List.of(
                    "Silva",
                    "Santos",
                    "Oliveira",
                    "Souza",
                    "Rodrigues",
                    "Ferreira",
                    "Alves",
                    "Pereira",
                    "Lima",
                    "Gomes",
                    "Costa",
                    "Ribeiro",
                    "Martins",
                    "Carvalho",
                    "Almeida",
                    "Lopes",
                    "Soares",
                    "Fernandes",
                    "Vieira",
                    "Barbosa",
                    "Rocha",
                    "Dias",
                    "Nascimento",
                    "Andrade",
                    "Moreira",
                    "Nunes",
                    "Marques",
                    "Machado",
                    "Mendes",
                    "Freitas",
                    "Cardoso",
                    "Ramos",
                    "Gonçalves",
                    "Santana",
                    "Teixeira",
                    "Araújo",
                    "Moura",
                    "Correia",
                    "Pinto",
                    "Campos");

    /** Ramos de atividade: as palavras da razão social e do nome fantasia. */
    static final List<Activity> ACTIVITIES =
            List.of(
                    new Activity("Comércio de Alimentos", "Alimentos"),
                    new Activity("Serviços de Informática", "Tecnologia"),
                    new Activity("Transportes", "Transportes"),
                    new Activity("Construções", "Construtora"),
                    new Activity("Comércio de Materiais de Construção", "Materiais"),
                    new Activity("Consultoria Empresarial", "Consultoria"),
                    new Activity("Indústria de Confecções", "Confecções"),
                    new Activity("Comércio de Calçados", "Calçados"),
                    new Activity("Serviços Médicos", "Clínica"),
                    new Activity("Comércio Varejista", "Comercial"),
                    new Activity("Agropecuária", "Agro"),
                    new Activity("Engenharia", "Engenharia"),
                    new Activity("Distribuidora de Bebidas", "Bebidas"),
                    new Activity("Serviços Contábeis", "Contabilidade"),
                    new Activity("Comércio de Peças Automotivas", "Autopeças"),
                    new Activity("Gráfica e Editora", "Gráfica"));

    /** Terminações da razão social. */
    static final List<String> COMPANY_SUFFIXES = List.of("Ltda", "S.A.", "Ltda ME", "Ltda EPP");

    /**
     * Faixas de CEP de cada estado, como os cinco primeiros dígitos (limites incluídos), das faixas
     * que os Correios atribuem por estado. Um CEP gerado cai dentro delas; ele não é conferido com
     * o cadastro de logradouros.
     */
    static final Map<String, List<int[]>> CEP_RANGES = cepRanges();

    /**
     * O código de estado que o título de eleitor traz nas posições 9 e 10 (Resolução TSE nº
     * 23.659/2021; 28 é ZZ, eleitores no exterior, que uma pessoa de um estado nunca recebe).
     */
    static final Map<String, String> TITULO_UF_CODES = tituloUfCodes();

    /**
     * Domínios reservados para documentação e testes (RFC 2606): nenhum e-mail chega a uma pessoa.
     */
    static final List<String> EMAIL_DOMAINS = List.of("example.com", "example.net", "example.org");

    /** Letras acentuadas das tabelas acima e a sua letra ASCII, para endereços de e-mail. */
    static final Map<Character, Character> FOLD = fold();

    private Tables() {}

    /** Um ramo de atividade: as palavras da razão social e do nome fantasia. */
    record Activity(String legal, String trade) {}

    private static Map<String, List<int[]>> cepRanges() {
        Map<String, List<int[]>> ranges = new LinkedHashMap<>();
        ranges.put("AC", List.of(new int[] {69900, 69999}));
        ranges.put("AL", List.of(new int[] {57000, 57999}));
        ranges.put("AM", List.of(new int[] {69000, 69299}, new int[] {69400, 69899}));
        ranges.put("AP", List.of(new int[] {68900, 68999}));
        ranges.put("BA", List.of(new int[] {40000, 48999}));
        ranges.put("CE", List.of(new int[] {60000, 63999}));
        ranges.put("DF", List.of(new int[] {70000, 72799}, new int[] {73000, 73699}));
        ranges.put("ES", List.of(new int[] {29000, 29999}));
        ranges.put("GO", List.of(new int[] {72800, 72999}, new int[] {73700, 76799}));
        ranges.put("MA", List.of(new int[] {65000, 65999}));
        ranges.put("MG", List.of(new int[] {30000, 39999}));
        ranges.put("MS", List.of(new int[] {79000, 79999}));
        ranges.put("MT", List.of(new int[] {78000, 78899}));
        ranges.put("PA", List.of(new int[] {66000, 68899}));
        ranges.put("PB", List.of(new int[] {58000, 58999}));
        ranges.put("PE", List.of(new int[] {50000, 56999}));
        ranges.put("PI", List.of(new int[] {64000, 64999}));
        ranges.put("PR", List.of(new int[] {80000, 87999}));
        ranges.put("RJ", List.of(new int[] {20000, 28999}));
        ranges.put("RN", List.of(new int[] {59000, 59999}));
        ranges.put("RO", List.of(new int[] {76800, 76999}));
        ranges.put("RR", List.of(new int[] {69300, 69399}));
        ranges.put("RS", List.of(new int[] {90000, 99999}));
        ranges.put("SC", List.of(new int[] {88000, 89999}));
        ranges.put("SE", List.of(new int[] {49000, 49999}));
        ranges.put("SP", List.of(new int[] {1000, 19999}));
        ranges.put("TO", List.of(new int[] {77000, 77999}));
        return Collections.unmodifiableMap(ranges);
    }

    private static Map<String, String> tituloUfCodes() {
        Map<String, String> codes = new LinkedHashMap<>();
        codes.put("SP", "01");
        codes.put("MG", "02");
        codes.put("RJ", "03");
        codes.put("RS", "04");
        codes.put("BA", "05");
        codes.put("PR", "06");
        codes.put("CE", "07");
        codes.put("PE", "08");
        codes.put("SC", "09");
        codes.put("GO", "10");
        codes.put("MA", "11");
        codes.put("PB", "12");
        codes.put("PA", "13");
        codes.put("ES", "14");
        codes.put("PI", "15");
        codes.put("RN", "16");
        codes.put("AL", "17");
        codes.put("MT", "18");
        codes.put("MS", "19");
        codes.put("DF", "20");
        codes.put("SE", "21");
        codes.put("AM", "22");
        codes.put("RO", "23");
        codes.put("AC", "24");
        codes.put("AP", "25");
        codes.put("RR", "26");
        codes.put("TO", "27");
        return Collections.unmodifiableMap(codes);
    }

    private static Map<Character, Character> fold() {
        Map<Character, Character> fold = new LinkedHashMap<>();
        fold.put('á', 'a');
        fold.put('â', 'a');
        fold.put('ã', 'a');
        fold.put('é', 'e');
        fold.put('ê', 'e');
        fold.put('í', 'i');
        fold.put('ó', 'o');
        fold.put('ô', 'o');
        fold.put('õ', 'o');
        fold.put('ú', 'u');
        fold.put('ç', 'c');
        return Collections.unmodifiableMap(fold);
    }
}
