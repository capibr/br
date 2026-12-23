"""Data tables of the generator (internal).

The same tables live in the TypeScript ``tables.ts``, the PHP ``Tables.php`` and in
``spec/gerador.json`` (``tables``), and the parity tests of every language compare them,
since a seeded draw only gives the same result in every language when the lists match.

The names are a short list of common Brazilian names chosen for test data: they are
illustrative, not statistics, and carry no frequency.
"""

from __future__ import annotations

from typing import NamedTuple


class Activity(NamedTuple):
    """A line of business: its words in the razão social and in the nome fantasia."""

    legal: str
    trade: str


UFS: tuple[str, ...] = (
    "AC",
    "AL",
    "AM",
    "AP",
    "BA",
    "CE",
    "DF",
    "ES",
    "GO",
    "MA",
    "MG",
    "MS",
    "MT",
    "PA",
    "PB",
    "PE",
    "PI",
    "PR",
    "RJ",
    "RN",
    "RO",
    "RR",
    "RS",
    "SC",
    "SE",
    "SP",
    "TO",
)
"""The 27 federative units, in alphabetical order (the order of a random draw)."""

FIRST_NAMES: dict[str, tuple[str, ...]] = {
    "F": (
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
        "Viviane",
    ),
    "M": (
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
        "Samuel",
    ),
}
"""First names by sex."""

SURNAMES: tuple[str, ...] = (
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
    "Campos",
)
"""Surnames."""

ACTIVITIES: tuple[Activity, ...] = (
    Activity("Comércio de Alimentos", "Alimentos"),
    Activity("Serviços de Informática", "Tecnologia"),
    Activity("Transportes", "Transportes"),
    Activity("Construções", "Construtora"),
    Activity("Comércio de Materiais de Construção", "Materiais"),
    Activity("Consultoria Empresarial", "Consultoria"),
    Activity("Indústria de Confecções", "Confecções"),
    Activity("Comércio de Calçados", "Calçados"),
    Activity("Serviços Médicos", "Clínica"),
    Activity("Comércio Varejista", "Comercial"),
    Activity("Agropecuária", "Agro"),
    Activity("Engenharia", "Engenharia"),
    Activity("Distribuidora de Bebidas", "Bebidas"),
    Activity("Serviços Contábeis", "Contabilidade"),
    Activity("Comércio de Peças Automotivas", "Autopeças"),
    Activity("Gráfica e Editora", "Gráfica"),
)
"""Lines of business of a company."""

COMPANY_SUFFIXES: tuple[str, ...] = (
    "Ltda",
    "S.A.",
    "Ltda ME",
    "Ltda EPP",
)
"""Endings of a razão social."""

CEP_RANGES: dict[str, tuple[tuple[int, int], ...]] = {
    "AC": ((69900, 69999),),
    "AL": ((57000, 57999),),
    "AM": (
        (69000, 69299),
        (69400, 69899),
    ),
    "AP": ((68900, 68999),),
    "BA": ((40000, 48999),),
    "CE": ((60000, 63999),),
    "DF": (
        (70000, 72799),
        (73000, 73699),
    ),
    "ES": ((29000, 29999),),
    "GO": (
        (72800, 72999),
        (73700, 76799),
    ),
    "MA": ((65000, 65999),),
    "MG": ((30000, 39999),),
    "MS": ((79000, 79999),),
    "MT": ((78000, 78899),),
    "PA": ((66000, 68899),),
    "PB": ((58000, 58999),),
    "PE": ((50000, 56999),),
    "PI": ((64000, 64999),),
    "PR": ((80000, 87999),),
    "RJ": ((20000, 28999),),
    "RN": ((59000, 59999),),
    "RO": ((76800, 76999),),
    "RR": ((69300, 69399),),
    "RS": ((90000, 99999),),
    "SC": ((88000, 89999),),
    "SE": ((49000, 49999),),
    "SP": ((1000, 19999),),
    "TO": ((77000, 77999),),
}
"""The five-digit CEP prefixes of each state, as inclusive ranges (Correios)."""

TITULO_UF_CODES: dict[str, str] = {
    "SP": "01",
    "MG": "02",
    "RJ": "03",
    "RS": "04",
    "BA": "05",
    "PR": "06",
    "CE": "07",
    "PE": "08",
    "SC": "09",
    "GO": "10",
    "MA": "11",
    "PB": "12",
    "PA": "13",
    "ES": "14",
    "PI": "15",
    "RN": "16",
    "AL": "17",
    "MT": "18",
    "MS": "19",
    "DF": "20",
    "SE": "21",
    "AM": "22",
    "RO": "23",
    "AC": "24",
    "AP": "25",
    "RR": "26",
    "TO": "27",
}
"""The state code that the título de eleitor carries in positions 9 and 10.

Resolução TSE nº 23.659/2021; 28 is ZZ, voters abroad, which a person of a state never gets.
"""

EMAIL_DOMAINS: tuple[str, ...] = (
    "example.com",
    "example.net",
    "example.org",
)
"""Domains reserved for documentation and tests (RFC 2606): no mail ever reaches a person."""

FOLD: dict[str, str] = {
    "á": "a",
    "â": "a",
    "ã": "a",
    "é": "e",
    "ê": "e",
    "í": "i",
    "ó": "o",
    "ô": "o",
    "õ": "o",
    "ú": "u",
    "ç": "c",
}
"""Accented letters of the tables above and their ASCII letter, for e-mail addresses."""
