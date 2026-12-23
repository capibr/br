# Gerado por scripts/generate.py a partir de
# packages/js/ddd/scripts/codigos-nacionais.json. Não edite.
#
# Fonte: Anatel, Plano Geral de Códigos Nacionais (PGCN) e Áreas Locais, consultados em
# 2026-12-23 em:
#   https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749
#   https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1745-resolucao-755
#   https://agenciagov.ebc.com.br/noticias/202601/implementacao-das-novas-areas-locais-da-telefonia-fixa-comeca-em-janeiro-com-reducao-de-4-118-para-67-areas
"""Todos os Códigos Nacionais em vigor, em ordem crescente (interno)."""

from __future__ import annotations

from capibr.ddd._info import DddInfo

CODES: tuple[DddInfo, ...] = (
    DddInfo(
        "11",
        "SP",
        ("SP",),
        ("São Paulo", "Guarulhos", "Osasco", "Santo André", "São Bernardo do Campo"),
    ),
    DddInfo("12", "SP", ("SP",), ("São José dos Campos", "Taubaté", "Jacareí")),
    DddInfo("13", "SP", ("SP",), ("Santos", "São Vicente", "Guarujá")),
    DddInfo("14", "SP", ("SP",), ("Bauru", "Marília")),
    DddInfo("15", "SP", ("SP",), ("Sorocaba", "Votorantim", "Itapetininga")),
    DddInfo("16", "SP", ("SP",), ("Ribeirão Preto", "Sertãozinho", "Jaboticabal")),
    DddInfo("17", "SP", ("SP",), ("São José do Rio Preto",)),
    DddInfo("18", "SP", ("SP",), ("Presidente Prudente", "Araçatuba")),
    DddInfo("19", "SP", ("SP",), ("Campinas", "Americana", "Sumaré")),
    DddInfo(
        "21",
        "RJ",
        ("RJ",),
        ("Rio de Janeiro", "Niterói", "São Gonçalo", "Duque de Caxias", "Nova Iguaçu"),
    ),
    DddInfo("22", "RJ", ("RJ",), ("Campos dos Goytacazes",)),
    DddInfo("24", "RJ", ("RJ",), ("Petrópolis", "Volta Redonda")),
    DddInfo("27", "ES", ("ES",), ("Vitória", "Cariacica")),
    DddInfo("28", "ES", ("ES",), ("Cachoeiro de Itapemirim",)),
    DddInfo("31", "MG", ("MG",), ("Belo Horizonte", "Ipatinga", "Sete Lagoas")),
    DddInfo("32", "MG", ("MG",), ("Juiz de Fora",)),
    DddInfo("33", "MG", ("MG",), ("Governador Valadares", "Caratinga")),
    DddInfo("34", "MG", ("MG",), ("Uberlândia", "Araguari")),
    DddInfo("35", "MG", ("MG",), ("Poços de Caldas", "Varginha")),
    DddInfo("37", "MG", ("MG",), ("Divinópolis", "Itaúna", "Pará de Minas")),
    DddInfo("38", "MG", ("MG",), ("Montes Claros", "Unaí")),
    DddInfo("41", "PR", ("PR",), ("Curitiba", "São José dos Pinhais", "Colombo")),
    DddInfo("42", "PR", ("PR",), ("Ponta Grossa", "Guarapuava")),
    DddInfo("43", "PR", ("PR",), ("Londrina", "Apucarana", "Arapongas")),
    DddInfo("44", "PR", ("PR",), ("Maringá", "Umuarama", "Campo Mourão")),
    DddInfo("45", "PR", ("PR",), ("Cascavel", "Toledo")),
    DddInfo("46", "PR", ("PR",), ("Pato Branco", "Francisco Beltrão")),
    DddInfo("47", "SC", ("SC",), ("Joinville", "Blumenau", "Itajaí")),
    DddInfo("48", "SC", ("SC",), ("Florianópolis", "São José", "Criciúma")),
    DddInfo("49", "SC", ("SC",), ("Chapecó", "Lages", "Joaçaba")),
    DddInfo("51", "RS", ("RS",), ("Porto Alegre", "Canoas", "Novo Hamburgo")),
    DddInfo("53", "RS", ("RS",), ("Pelotas",)),
    DddInfo("54", "RS", ("RS",), ("Caxias do Sul", "Passo Fundo", "Bento Gonçalves")),
    DddInfo("55", "RS", ("RS",), ("Santa Maria", "Uruguaiana")),
    DddInfo("61", "DF", ("DF", "GO"), ("Brasília", "Luziânia", "Valparaíso de Goiás")),
    DddInfo("62", "GO", ("GO",), ("Goiânia", "Aparecida de Goiânia", "Anápolis")),
    DddInfo("63", "TO", ("TO",), ("Palmas", "Gurupi")),
    DddInfo("64", "GO", ("GO",), ("Rio Verde",)),
    DddInfo("65", "MT", ("MT",), ("Cuiabá", "Várzea Grande")),
    DddInfo("66", "MT", ("MT",), ("Rondonópolis", "Sinop")),
    DddInfo("67", "MS", ("MS",), ("Campo Grande", "Dourados")),
    DddInfo("68", "AC", ("AC",), ("Rio Branco",)),
    DddInfo("69", "RO", ("RO",), ("Porto Velho", "Ariquemes")),
    DddInfo("71", "BA", ("BA",), ("Salvador", "Camaçari")),
    DddInfo("73", "BA", ("BA",), ("Ilhéus",)),
    DddInfo("74", "BA", ("BA",), ("Juazeiro",)),
    DddInfo("75", "BA", ("BA",), ("Feira de Santana",)),
    DddInfo("77", "BA", ("BA",), ("Vitória da Conquista", "Barreiras")),
    DddInfo("79", "SE", ("SE",), ("Aracaju",)),
    DddInfo("81", "PE", ("PE",), ("Recife", "Caruaru")),
    DddInfo("82", "AL", ("AL",), ("Maceió", "Arapiraca")),
    DddInfo("83", "PB", ("PB",), ("João Pessoa", "Campina Grande", "Patos")),
    DddInfo("84", "RN", ("RN",), ("Natal", "Mossoró", "Parnamirim")),
    DddInfo("85", "CE", ("CE",), ("Fortaleza",)),
    DddInfo("86", "PI", ("PI",), ("Teresina", "Parnaíba")),
    DddInfo("87", "PE", ("PE",), ("Petrolina",)),
    DddInfo("88", "CE", ("CE",), ("Juazeiro do Norte", "Sobral")),
    DddInfo("89", "PI", ("PI",), ("Picos",)),
    DddInfo("91", "PA", ("PA",), ("Belém", "Ananindeua")),
    DddInfo("92", "AM", ("AM",), ("Manaus", "Parintins")),
    DddInfo("93", "PA", ("PA",), ("Santarém", "Altamira")),
    DddInfo("94", "PA", ("PA",), ("Marabá",)),
    DddInfo("95", "RR", ("RR",), ("Boa Vista",)),
    DddInfo("96", "AP", ("AP",), ("Macapá",)),
    DddInfo("97", "AM", ("AM",), ("Tefé",)),
    DddInfo("98", "MA", ("MA",), ("São Luís",)),
    DddInfo("99", "MA", ("MA",), ("Imperatriz", "Açailândia")),
)
