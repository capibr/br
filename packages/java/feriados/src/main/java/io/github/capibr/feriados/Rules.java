// ARQUIVO GERADO, não edite: rode `java scripts/GenerateTables.java` em packages/java.
// Fonte: packages/js/feriados/scripts/regras.json, lido destas páginas oficiais em 2026-12-23:
// - https://legis.senado.leg.br/norma/542212/publicacao/34620063
// -
// https://agenciagov.ebc.com.br/noticias/202512/confira-o-calendario-oficial-de-feriados-nacionais-e-pontos-facultativos-em-2026
// - https://planalto.gov.br/ccivil_03/leis/L9093.htm
// - https://www.planalto.gov.br/ccivil_03/leis/l1266impressao.htm
// -
// https://www2.camara.leg.br/legin/fed/lei/1980-1987/lei-6802-30-junho-1980-357065-publicacaooriginal-1-pl.html
// - https://legis.senado.leg.br/norma/552483/publicacao/15677132
// -
// https://www2.camara.leg.br/legin/fed/lei/2023/lei-14759-21-dezembro-2023-795091-publicacaooriginal-170522-pl.html
// - https://tjac.jus.br/wp-content/uploads/2024/12/Portaria_PRESI_TJAC_5792_2024.pdf
// - https://www.jfal.jus.br/noticias/6685/Portaria%20n.%20199-2025-feriados-2026.pdf
// -
// https://sintse.tse.jus.br/documentos/2023/Out/31/diario-da-justica-eletronico-tres-destaques/portaria-no-244-2023-torna-publico-o-calendario-de-feriados-para-o-exercicio-de-2024-no-ambito-do-tr
// -
// https://portal.trt11.jus.br/index.php/sociedades/calendarios/calendario-susp/704-elevacao-do-amazonas-a-categoria-de-provincia-8
// - https://www.tjba.jus.br/primeiravice/wp-content/uploads/2018/02/constituicaoestadualbahia.pdf
// -
// https://sintse.tse.jus.br/documentos/2026/Abr/10/diario-da-justica-eletronico-tres-destaques/portaria-conjunta-no-3-2026-altera-o-anexo-da-portaria-conjunta-no-7-de-28-de-novembro-de-2025-que
// -
// https://www.tjdft.jus.br/institucional/imprensa/noticias/2020/novembro/tjdft-tem-funcionamento-normal-no-dia-do-evangelico
// -
// https://trf2.jus.br/sites/default/publico/2026-12/sei_2158850_portaria_pres_604_feriados-2027-na-sjes.pdf
// -
// https://sintse.tse.jus.br/documentos/2025/Jan/22/diario-da-justica-eletronico-tres-destaques/portaria-no-1-2025-disciplina-os-dias-de-feriados-e-pontos-facultativos-no-ano-de-2025-no-ambito
// -
// https://sintse.tse.jus.br/documentos/2025/Jan/8/diario-da-justica-eletronico-tres-destaques/portaria-no-493-2024-torna-publico-o-calendario-forense-oficial-do-ano-de-2025-no-ambito-da-justica
// - https://agenciadenoticias.ms.gov.br/wp-content/uploads/2025/01/decreto-feriados.pdf
// - https://trf1.jus.br/sjpa/conteudo/SEI_22086919_Portaria_SJPA_Diref_17.pdf
// -
// https://sintse.tse.jus.br/documentos/2023/Dez/1/diario-da-justica-eletronico-tres-destaques/portaria-no-359-2023-divulga-o-calendario-de-feriados-civis-da-justica-eleitoral-para-o-exercicio-de-2024
// - https://www.tre-pe.jus.br/institucional/feriados
// -
// https://sintse.tse.jus.br/documentos/2023/Dez/7/diario-da-justica-eletronico-tres-destaques/portaria-no-423-2023-institui-o-calendario-de-feriados-para-o-ano-de-2024-no-ambito-do-tribunal-regional-do-piaui
// - https://trf2.jus.br/sites/default/publico/motivo-ato/2025-12/SEI_1420331_Portaria_PRES_844.pdf
// - https://atos.tjrn.jus.br/files/original111309202501166788e9c5e0a1e.pdf
// -
// https://www.trt4.jus.br/portais/documento-ato/1066534/Portaria%2013%20-%20Calend%C3%A1rio%20Oficial%20de%202027.pdf
// -
// https://sintse.tse.jus.br/documentos/2025/Jan/10/diario-da-justica-eletronico-tres-destaques/portaria-no-9-2025-estabelece-o-calendario-de-feriados-e-pontos-facultativos-no-ambito-da-justica
// -
// https://sintse.tse.jus.br/documentos/2025/Jan/7/diario-da-justica-eletronico-tres-destaques/portaria-no-331-2024-dispoe-sobre-os-feriados-e-os-pontos-facultativos-do-exercicio-2025-no-ambito
// -
// https://sintse.tse.jus.br/documentos/2025/Dez/1/diario-da-justica-eletronico-tres-destaques/portaria-no-261-2025-no-exercicio-de-2026-nao-havera-expediente-no-ambito-da-justica-eleitoral-de
// -
// https://sintse.tse.jus.br/documentos/2025/Ago/29/diario-da-justica-eletronico-tres-destaques/portaria-normativa-conjunta-no-27-2025-divulga-o-calendario-relativo-ao-ano-de-2026
// - https://trf1.jus.br/sjto/conteudo/impressos/1697-Portaria_SJTO_Diref_21993179.pdf

package io.github.capibr.feriados;

import java.util.List;

/** As regras de feriado (internas), na ordem de regras.json. */
final class Rules {
    /** Todas as regras: um dia fixo do ano, ou um dia contado a partir do domingo de Páscoa. */
    static final List<Rule> RULES =
            List.of(
                    new Rule(
                            "confraternizacao",
                            "Confraternização Universal",
                            HolidayType.NATIONAL,
                            null,
                            1,
                            1,
                            null,
                            1950,
                            "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "carnaval-segunda",
                            "Carnaval (segunda-feira)",
                            HolidayType.OPTIONAL,
                            null,
                            0,
                            0,
                            -48,
                            0,
                            "Ponto facultativo federal (Portaria MGI nº 11.460/2025)"),
                    new Rule(
                            "carnaval-terca",
                            "Carnaval (terça-feira)",
                            HolidayType.OPTIONAL,
                            null,
                            0,
                            0,
                            -47,
                            0,
                            "Ponto facultativo federal (Portaria MGI nº 11.460/2025)"),
                    new Rule(
                            "paixao-de-cristo",
                            "Paixão de Cristo (Sexta-feira Santa)",
                            HolidayType.NATIONAL,
                            null,
                            0,
                            0,
                            -2,
                            0,
                            "Lei nº 9.093/1995, art. 2º; feriado nacional na Portaria MGI nº 11.460/2025"),
                    new Rule(
                            "tiradentes",
                            "Tiradentes",
                            HolidayType.NATIONAL,
                            null,
                            4,
                            21,
                            null,
                            1951,
                            "Lei nº 1.266/1950, art. 3º; Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "trabalho",
                            "Dia Mundial do Trabalho",
                            HolidayType.NATIONAL,
                            null,
                            5,
                            1,
                            null,
                            1949,
                            "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "corpus-christi",
                            "Corpus Christi",
                            HolidayType.OPTIONAL,
                            null,
                            0,
                            0,
                            60,
                            0,
                            "Ponto facultativo federal (Portaria MGI nº 11.460/2025)"),
                    new Rule(
                            "independencia",
                            "Independência do Brasil",
                            HolidayType.NATIONAL,
                            null,
                            9,
                            7,
                            null,
                            1949,
                            "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "aparecida",
                            "Nossa Senhora Aparecida",
                            HolidayType.NATIONAL,
                            null,
                            10,
                            12,
                            null,
                            1980,
                            "Lei nº 6.802/1980, art. 1º"),
                    new Rule(
                            "finados",
                            "Finados",
                            HolidayType.NATIONAL,
                            null,
                            11,
                            2,
                            null,
                            2003,
                            "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "republica",
                            "Proclamação da República",
                            HolidayType.NATIONAL,
                            null,
                            11,
                            15,
                            null,
                            1949,
                            "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "consciencia-negra",
                            "Dia Nacional de Zumbi e da Consciência Negra",
                            HolidayType.NATIONAL,
                            null,
                            11,
                            20,
                            null,
                            2024,
                            "Lei nº 14.759/2023, art. 1º"),
                    new Rule(
                            "natal",
                            "Natal",
                            HolidayType.NATIONAL,
                            null,
                            12,
                            25,
                            null,
                            1949,
                            "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)"),
                    new Rule(
                            "ac-catolico",
                            "Dia do Católico",
                            HolidayType.STATE,
                            "AC",
                            1,
                            20,
                            null,
                            2017,
                            "Lei estadual nº 3.137/2016 (AC)"),
                    new Rule(
                            "ac-evangelico",
                            "Dia do Evangélico",
                            HolidayType.STATE,
                            "AC",
                            1,
                            23,
                            null,
                            2005,
                            "Lei estadual nº 1.538/2004 (AC)"),
                    new Rule(
                            "ac-mulher",
                            "Dia Internacional da Mulher",
                            HolidayType.STATE,
                            "AC",
                            3,
                            8,
                            null,
                            2002,
                            "Lei estadual nº 1.411/2001 (AC)"),
                    new Rule(
                            "ac-aniversario",
                            "Aniversário do Estado do Acre",
                            HolidayType.STATE,
                            "AC",
                            6,
                            15,
                            null,
                            1965,
                            "Lei estadual nº 14/1964 (AC)"),
                    new Rule(
                            "ac-amazonia",
                            "Dia da Amazônia",
                            HolidayType.STATE,
                            "AC",
                            9,
                            5,
                            null,
                            1969,
                            "Lei estadual nº 243/1968 (AC)"),
                    new Rule(
                            "ac-petropolis",
                            "Tratado de Petrópolis",
                            HolidayType.STATE,
                            "AC",
                            11,
                            17,
                            null,
                            1966,
                            "Lei estadual nº 57/1965 (AC)"),
                    new Rule(
                            "al-sao-joao",
                            "São João",
                            HolidayType.STATE,
                            "AL",
                            6,
                            24,
                            null,
                            1994,
                            "Lei estadual nº 5.508/1993 (AL)"),
                    new Rule(
                            "al-sao-pedro",
                            "São Pedro",
                            HolidayType.STATE,
                            "AL",
                            6,
                            29,
                            null,
                            1994,
                            "Lei estadual nº 5.509/1993 (AL)"),
                    new Rule(
                            "al-emancipacao",
                            "Emancipação Política de Alagoas",
                            HolidayType.STATE,
                            "AL",
                            9,
                            16,
                            null,
                            2026,
                            "Decreto estadual nº 106.093/2025 (AL); a fonte não cita lei"),
                    new Rule(
                            "ap-sao-jose",
                            "Dia de São José, Padroeiro do Estado do Amapá",
                            HolidayType.STATE,
                            "AP",
                            3,
                            19,
                            null,
                            2003,
                            "Lei estadual nº 667/2002 (AP)"),
                    new Rule(
                            "ap-cabralzinho",
                            "Dia de Cabralzinho",
                            HolidayType.STATE,
                            "AP",
                            5,
                            15,
                            null,
                            2018,
                            "Lei estadual nº 2.213/2017 (AP)"),
                    new Rule(
                            "ap-territorio",
                            "Criação do Território Federal do Amapá",
                            HolidayType.STATE,
                            "AP",
                            9,
                            13,
                            null,
                            1943,
                            "Decreto-Lei nº 5.812/1943, citado pelo TRE-AP"),
                    new Rule(
                            "ap-consciencia-negra",
                            "Dia da Consciência Negra",
                            HolidayType.STATE,
                            "AP",
                            11,
                            20,
                            null,
                            2008,
                            "Lei estadual nº 1.169/2007 (AP)"),
                    new Rule(
                            "am-provincia",
                            "Elevação do Amazonas à categoria de Província",
                            HolidayType.STATE,
                            "AM",
                            9,
                            5,
                            null,
                            2025,
                            "Feriado estadual (AM) no calendário do TRT-11 (RA 292/2018); a fonte não cita lei"),
                    new Rule(
                            "ba-independencia",
                            "Independência da Bahia",
                            HolidayType.STATE,
                            "BA",
                            7,
                            2,
                            null,
                            1990,
                            "Constituição do Estado da Bahia, art. 6º, § 3º"),
                    new Rule(
                            "ce-data-magna",
                            "Data Magna do Ceará",
                            HolidayType.STATE,
                            "CE",
                            3,
                            25,
                            null,
                            2026,
                            "Constituição do Estado do Ceará, art. 18, parágrafo único; Lei nº 9.093/1995, art. 1º, II"),
                    new Rule(
                            "df-evangelico",
                            "Dia do Evangélico",
                            HolidayType.STATE,
                            "DF",
                            11,
                            30,
                            null,
                            1996,
                            "Lei distrital nº 963/1995 (DF)"),
                    new Rule(
                            "es-penha",
                            "Nossa Senhora da Penha",
                            HolidayType.STATE,
                            "ES",
                            0,
                            0,
                            8,
                            2020,
                            "Lei estadual nº 11.010/2019 (ES), art. 1º"),
                    new Rule(
                            "ma-adesao",
                            "Adesão do Maranhão à Independência",
                            HolidayType.STATE,
                            "MA",
                            7,
                            28,
                            null,
                            1965,
                            "Lei estadual nº 2.457/1964 (MA), alterada pela Lei nº 10.520/2016"),
                    new Rule(
                            "mt-consciencia-negra",
                            "Dia da Consciência Negra",
                            HolidayType.STATE,
                            "MT",
                            11,
                            20,
                            null,
                            2003,
                            "Lei estadual nº 7.879/2002 (MT)"),
                    new Rule(
                            "ms-criacao",
                            "Criação do Estado de Mato Grosso do Sul",
                            HolidayType.STATE,
                            "MS",
                            10,
                            11,
                            null,
                            2025,
                            "Decreto estadual de feriados de 2025 (MS); a fonte não cita lei"),
                    new Rule(
                            "pa-adesao",
                            "Adesão do Grão-Pará à Independência do Brasil",
                            HolidayType.STATE,
                            "PA",
                            8,
                            15,
                            null,
                            1997,
                            "Lei estadual nº 5.999/1996 (PA)"),
                    new Rule(
                            "pb-data-magna",
                            "Data Magna do Estado da Paraíba",
                            HolidayType.STATE,
                            "PB",
                            8,
                            5,
                            null,
                            2016,
                            "Lei estadual nº 10.601/2015 (PB), art. 1º"),
                    new Rule(
                            "pe-data-magna",
                            "Data Magna de Pernambuco",
                            HolidayType.STATE,
                            "PE",
                            3,
                            6,
                            null,
                            2018,
                            "Lei estadual nº 16.241/2017 (PE)"),
                    new Rule(
                            "pi-dia-do-piaui",
                            "Dia do Piauí",
                            HolidayType.STATE,
                            "PI",
                            10,
                            19,
                            null,
                            1938,
                            "Lei estadual nº 176/1937 (PI)"),
                    new Rule(
                            "rj-sao-jorge",
                            "Dia de São Jorge",
                            HolidayType.STATE,
                            "RJ",
                            4,
                            23,
                            null,
                            2008,
                            "Lei estadual nº 5.198/2008 (RJ), art. 1º"),
                    new Rule(
                            "rn-martires",
                            "Dia dos Mártires de Cunhaú e Uruaçu",
                            HolidayType.STATE,
                            "RN",
                            10,
                            3,
                            null,
                            2007,
                            "Lei estadual nº 8.913/2006 (RN)"),
                    new Rule(
                            "rs-farroupilha",
                            "Revolução Farroupilha",
                            HolidayType.STATE,
                            "RS",
                            9,
                            20,
                            null,
                            1996,
                            "Lei nº 9.093/1995, art. 1º, II; Decreto estadual nº 36.180/1995 (RS)"),
                    new Rule(
                            "ro-instalacao",
                            "Instalação do Estado de Rondônia",
                            HolidayType.STATE,
                            "RO",
                            1,
                            4,
                            null,
                            2011,
                            "Lei estadual nº 2.291/2010 (RO)"),
                    new Rule(
                            "rr-data-magna",
                            "Data Magna do Estado de Roraima",
                            HolidayType.STATE,
                            "RR",
                            10,
                            5,
                            null,
                            2025,
                            "Constituição do Estado de Roraima, art. 9º; Lei nº 9.093/1995, art. 1º, II"),
                    new Rule(
                            "sp-revolucao",
                            "Revolução Constitucionalista de 1932 (Data Magna do Estado)",
                            HolidayType.STATE,
                            "SP",
                            7,
                            9,
                            null,
                            1998,
                            "Lei estadual nº 9.497/1997 (SP); Lei nº 9.093/1995"),
                    new Rule(
                            "se-emancipacao",
                            "Emancipação Política de Sergipe",
                            HolidayType.STATE,
                            "SE",
                            7,
                            8,
                            null,
                            2026,
                            "Constituição do Estado de Sergipe, art. 269"),
                    new Rule(
                            "to-bonfim",
                            "Dia do Senhor do Bonfim",
                            HolidayType.STATE,
                            "TO",
                            8,
                            15,
                            null,
                            2025,
                            "Lei estadual nº 4.509/2024 (TO)"),
                    new Rule(
                            "to-natividade",
                            "Nossa Senhora da Natividade, Padroeira do Tocantins",
                            HolidayType.STATE,
                            "TO",
                            9,
                            8,
                            null,
                            1994,
                            "Lei estadual nº 627/1993 (TO)"),
                    new Rule(
                            "to-criacao",
                            "Criação do Estado do Tocantins",
                            HolidayType.STATE,
                            "TO",
                            10,
                            5,
                            null,
                            1990,
                            "Lei estadual nº 98/1989 (TO)"));

    private Rules() {}
}
