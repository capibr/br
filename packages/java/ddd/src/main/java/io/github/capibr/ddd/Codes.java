// GENERATED FILE, do not edit: run `java scripts/GenerateTables.java` from packages/java.
// Source: packages/js/ddd/scripts/codigos-nacionais.json (Anatel, Plano Geral de Códigos
// Nacionais and Áreas Locais), read on 2026-12-23 at:
//   https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749
//   https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1745-resolucao-755
//
// https://agenciagov.ebc.com.br/noticias/202601/implementacao-das-novas-areas-locais-da-telefonia-fixa-comeca-em-janeiro-com-reducao-de-4-118-para-67-areas

package io.github.capibr.ddd;

import java.util.List;

/** Every Código Nacional in force, in ascending order (internal). */
final class Codes {
    static final List<DddInfo> CODES =
            List.of(
                    new DddInfo(
                            "11",
                            "SP",
                            List.of("SP"),
                            List.of(
                                    "São Paulo",
                                    "Guarulhos",
                                    "Osasco",
                                    "Santo André",
                                    "São Bernardo do Campo")),
                    new DddInfo(
                            "12",
                            "SP",
                            List.of("SP"),
                            List.of("São José dos Campos", "Taubaté", "Jacareí")),
                    new DddInfo(
                            "13", "SP", List.of("SP"), List.of("Santos", "São Vicente", "Guarujá")),
                    new DddInfo("14", "SP", List.of("SP"), List.of("Bauru", "Marília")),
                    new DddInfo(
                            "15",
                            "SP",
                            List.of("SP"),
                            List.of("Sorocaba", "Votorantim", "Itapetininga")),
                    new DddInfo(
                            "16",
                            "SP",
                            List.of("SP"),
                            List.of("Ribeirão Preto", "Sertãozinho", "Jaboticabal")),
                    new DddInfo("17", "SP", List.of("SP"), List.of("São José do Rio Preto")),
                    new DddInfo(
                            "18", "SP", List.of("SP"), List.of("Presidente Prudente", "Araçatuba")),
                    new DddInfo(
                            "19", "SP", List.of("SP"), List.of("Campinas", "Americana", "Sumaré")),
                    new DddInfo(
                            "21",
                            "RJ",
                            List.of("RJ"),
                            List.of(
                                    "Rio de Janeiro",
                                    "Niterói",
                                    "São Gonçalo",
                                    "Duque de Caxias",
                                    "Nova Iguaçu")),
                    new DddInfo("22", "RJ", List.of("RJ"), List.of("Campos dos Goytacazes")),
                    new DddInfo("24", "RJ", List.of("RJ"), List.of("Petrópolis", "Volta Redonda")),
                    new DddInfo("27", "ES", List.of("ES"), List.of("Vitória", "Cariacica")),
                    new DddInfo("28", "ES", List.of("ES"), List.of("Cachoeiro de Itapemirim")),
                    new DddInfo(
                            "31",
                            "MG",
                            List.of("MG"),
                            List.of("Belo Horizonte", "Ipatinga", "Sete Lagoas")),
                    new DddInfo("32", "MG", List.of("MG"), List.of("Juiz de Fora")),
                    new DddInfo(
                            "33",
                            "MG",
                            List.of("MG"),
                            List.of("Governador Valadares", "Caratinga")),
                    new DddInfo("34", "MG", List.of("MG"), List.of("Uberlândia", "Araguari")),
                    new DddInfo("35", "MG", List.of("MG"), List.of("Poços de Caldas", "Varginha")),
                    new DddInfo(
                            "37",
                            "MG",
                            List.of("MG"),
                            List.of("Divinópolis", "Itaúna", "Pará de Minas")),
                    new DddInfo("38", "MG", List.of("MG"), List.of("Montes Claros", "Unaí")),
                    new DddInfo(
                            "41",
                            "PR",
                            List.of("PR"),
                            List.of("Curitiba", "São José dos Pinhais", "Colombo")),
                    new DddInfo("42", "PR", List.of("PR"), List.of("Ponta Grossa", "Guarapuava")),
                    new DddInfo(
                            "43",
                            "PR",
                            List.of("PR"),
                            List.of("Londrina", "Apucarana", "Arapongas")),
                    new DddInfo(
                            "44",
                            "PR",
                            List.of("PR"),
                            List.of("Maringá", "Umuarama", "Campo Mourão")),
                    new DddInfo("45", "PR", List.of("PR"), List.of("Cascavel", "Toledo")),
                    new DddInfo(
                            "46", "PR", List.of("PR"), List.of("Pato Branco", "Francisco Beltrão")),
                    new DddInfo(
                            "47", "SC", List.of("SC"), List.of("Joinville", "Blumenau", "Itajaí")),
                    new DddInfo(
                            "48",
                            "SC",
                            List.of("SC"),
                            List.of("Florianópolis", "São José", "Criciúma")),
                    new DddInfo("49", "SC", List.of("SC"), List.of("Chapecó", "Lages", "Joaçaba")),
                    new DddInfo(
                            "51",
                            "RS",
                            List.of("RS"),
                            List.of("Porto Alegre", "Canoas", "Novo Hamburgo")),
                    new DddInfo("53", "RS", List.of("RS"), List.of("Pelotas")),
                    new DddInfo(
                            "54",
                            "RS",
                            List.of("RS"),
                            List.of("Caxias do Sul", "Passo Fundo", "Bento Gonçalves")),
                    new DddInfo("55", "RS", List.of("RS"), List.of("Santa Maria", "Uruguaiana")),
                    new DddInfo(
                            "61",
                            "DF",
                            List.of("DF", "GO"),
                            List.of("Brasília", "Luziânia", "Valparaíso de Goiás")),
                    new DddInfo(
                            "62",
                            "GO",
                            List.of("GO"),
                            List.of("Goiânia", "Aparecida de Goiânia", "Anápolis")),
                    new DddInfo("63", "TO", List.of("TO"), List.of("Palmas", "Gurupi")),
                    new DddInfo("64", "GO", List.of("GO"), List.of("Rio Verde")),
                    new DddInfo("65", "MT", List.of("MT"), List.of("Cuiabá", "Várzea Grande")),
                    new DddInfo("66", "MT", List.of("MT"), List.of("Rondonópolis", "Sinop")),
                    new DddInfo("67", "MS", List.of("MS"), List.of("Campo Grande", "Dourados")),
                    new DddInfo("68", "AC", List.of("AC"), List.of("Rio Branco")),
                    new DddInfo("69", "RO", List.of("RO"), List.of("Porto Velho", "Ariquemes")),
                    new DddInfo("71", "BA", List.of("BA"), List.of("Salvador", "Camaçari")),
                    new DddInfo("73", "BA", List.of("BA"), List.of("Ilhéus")),
                    new DddInfo("74", "BA", List.of("BA"), List.of("Juazeiro")),
                    new DddInfo("75", "BA", List.of("BA"), List.of("Feira de Santana")),
                    new DddInfo(
                            "77",
                            "BA",
                            List.of("BA"),
                            List.of("Vitória da Conquista", "Barreiras")),
                    new DddInfo("79", "SE", List.of("SE"), List.of("Aracaju")),
                    new DddInfo("81", "PE", List.of("PE"), List.of("Recife", "Caruaru")),
                    new DddInfo("82", "AL", List.of("AL"), List.of("Maceió", "Arapiraca")),
                    new DddInfo(
                            "83",
                            "PB",
                            List.of("PB"),
                            List.of("João Pessoa", "Campina Grande", "Patos")),
                    new DddInfo(
                            "84", "RN", List.of("RN"), List.of("Natal", "Mossoró", "Parnamirim")),
                    new DddInfo("85", "CE", List.of("CE"), List.of("Fortaleza")),
                    new DddInfo("86", "PI", List.of("PI"), List.of("Teresina", "Parnaíba")),
                    new DddInfo("87", "PE", List.of("PE"), List.of("Petrolina")),
                    new DddInfo("88", "CE", List.of("CE"), List.of("Juazeiro do Norte", "Sobral")),
                    new DddInfo("89", "PI", List.of("PI"), List.of("Picos")),
                    new DddInfo("91", "PA", List.of("PA"), List.of("Belém", "Ananindeua")),
                    new DddInfo("92", "AM", List.of("AM"), List.of("Manaus", "Parintins")),
                    new DddInfo("93", "PA", List.of("PA"), List.of("Santarém", "Altamira")),
                    new DddInfo("94", "PA", List.of("PA"), List.of("Marabá")),
                    new DddInfo("95", "RR", List.of("RR"), List.of("Boa Vista")),
                    new DddInfo("96", "AP", List.of("AP"), List.of("Macapá")),
                    new DddInfo("97", "AM", List.of("AM"), List.of("Tefé")),
                    new DddInfo("98", "MA", List.of("MA"), List.of("São Luís")),
                    new DddInfo("99", "MA", List.of("MA"), List.of("Imperatriz", "Açailândia")));

    private Codes() {}
}
