"""As tabelas de dados do gerador (interno).

As mesmas tabelas estão no ``tables.ts`` do TypeScript, no ``Tables.php`` do PHP e em
``spec/fake-data.json`` (``tables``), e os testes de paridade de toda linguagem as
comparam, já que um sorteio com semente só dá o mesmo resultado em toda linguagem quando
as listas são iguais.

Os nomes são uma lista curta de nomes brasileiros comuns escolhidos para dados de teste:
servem de ilustração, não são estatística e não trazem frequência.
"""

from __future__ import annotations

from typing import NamedTuple


class Activity(NamedTuple):
    """Um ramo de atividade: as suas palavras na razão social e no nome fantasia."""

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
"""As 27 unidades federativas, em ordem alfabética (a ordem de um sorteio)."""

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
"""Prenomes por sexo."""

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
"""Sobrenomes."""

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
"""Ramos de atividade de uma empresa."""

COMPANY_SUFFIXES: tuple[str, ...] = (
    "Ltda",
    "S.A.",
    "Ltda ME",
    "Ltda EPP",
)
"""Terminações de uma razão social."""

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
"""Os prefixos de CEP de cinco dígitos de cada estado, em faixas fechadas (Correios)."""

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
"""O código do estado que o título de eleitor traz nas posições 9 e 10.

Resolução TSE nº 23.659/2021; 28 é ZZ, eleitores no exterior, que uma pessoa de um estado
nunca recebe.
"""

EMAIL_DOMAINS: tuple[str, ...] = (
    "example.com",
    "example.net",
    "example.org",
)
"""Domínios reservados para documentação e testes (RFC 2606): nenhum e-mail chega a uma pessoa."""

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
"""As letras acentuadas das tabelas acima e a sua letra ASCII, para endereços de e-mail."""
