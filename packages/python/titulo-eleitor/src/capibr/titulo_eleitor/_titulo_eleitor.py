"""O validador de título de eleitor."""

from __future__ import annotations

from capibr.core import AbstractValidatableDocument, ReasonCode, random_int


class TituloEleitor(AbstractValidatableDocument):
    """Valida números de título de eleitor.

    Os 12 dígitos são um número sequencial de 8 dígitos, o código de 2 dígitos do
    estado em que a inscrição foi feita (01 a 28) e dois DVs de módulo 11: o primeiro
    sobre o número sequencial, o segundo sobre o código do estado seguido do primeiro
    DV (Resolução TSE nº 23.659/2021, art. 36).

    O título de eleitor não tem máscara canônica: ``format()`` devolve os dígitos.
    """

    @staticmethod
    def generate() -> str:
        """Gera um título de eleitor válido (12 dígitos, sem máscara).

        O TypeScript e o PHP aceitam uma opção ``formatted`` que não muda nada; sem
        máscara a aplicar, o gerador em Python não recebe argumento, como o da CNH.
        """
        # Número sequencial de 8 dígitos e um código de estado de 01 a 28.
        serial = str(random_int(1, 99999999)).zfill(8)
        uf = str(random_int(1, 28)).zfill(2)
        dv1 = _first_check_digit(serial)
        return f"{serial}{uf}{dv1}{_second_check_digit(uf, dv1)}"

    def _document_name(self) -> str:
        return "titulo-eleitor"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 12:
            return ReasonCode.WRONG_LENGTH

        # A Justiça Eleitoral não emite sequências de dígitos iguais.
        if len(set(digits)) == 1:
            return ReasonCode.KNOWN_INVALID

        uf = digits[8:10]
        dv1 = _first_check_digit(digits[:8])
        dv2 = _second_check_digit(uf, dv1)
        if digits[10:] != f"{dv1}{dv2}":
            return ReasonCode.BAD_CHECK_DIGIT

        # O código do estado vai de 01 (SP) a 28 (Exterior, ZZ): Resolução TSE nº
        # 23.659/2021, art. 36, parágrafo único, alínea b.
        if not 1 <= int(uf) <= 28:
            return ReasonCode.UNKNOWN_UF

        return None


def _first_check_digit(serial: str) -> int:
    """Soma ponderada do número sequencial (pesos de 2 a 9), módulo 11; 10 dá 0."""
    dv = sum(int(d) * (i + 2) for i, d in enumerate(serial)) % 11
    return 0 if dv == 10 else dv


def _second_check_digit(uf: str, dv1: int) -> int:
    """Dígitos do código do estado e o primeiro DV (pesos 7, 8, 9), módulo 11; 10 dá 0."""
    dv = (dv1 * 9 + sum(int(d) * (i + 7) for i, d in enumerate(uf))) % 11
    return 0 if dv == 10 else dv
