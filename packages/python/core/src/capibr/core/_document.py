"""O contrato dos validadores e a classe base que todo pacote de documento estende."""

from __future__ import annotations

import re
from abc import ABC, abstractmethod
from collections.abc import Iterable
from typing import Protocol, TypeVar, runtime_checkable

from capibr.core._errors import ValidationError
from capibr.core._reason import ReasonCode
from capibr.core._result import DocumentMeta, ValidationResult

_Doc = TypeVar("_Doc", bound="AbstractValidatableDocument")


@runtime_checkable
class ValidatableDocument(Protocol):
    """Contrato dos validadores de documento.

    Validação detalhada, um atalho booleano, validação que lança exceção, listas de
    permissão e de bloqueio que ignoram a máscara e acesso ao valor de entrada.
    """

    def validate(self) -> ValidationResult:
        """Valida o valor atual e devolve o resultado detalhado."""
        ...

    def is_valid(self) -> bool:
        """Atalho booleano de :meth:`validate`: verdadeiro quando o valor é válido."""
        ...

    def validate_or_fail(self) -> None:
        """Valida ou lança um :class:`ValidationError` com o motivo."""
        ...

    def deny_list(self, values: Iterable[str]) -> ValidatableDocument:
        """Rejeita os valores dados, seja qual for o dígito verificador (ignora a máscara)."""
        ...

    def allow_list(self, values: Iterable[str]) -> ValidatableDocument:
        """Aceita os valores dados, seja qual for o dígito verificador (ignora a máscara)."""
        ...

    def raw(self) -> str:
        """Devolve o valor de entrada como foi recebido."""
        ...

    def strip(self) -> str:
        """Devolve o valor canônico, sem nenhum caractere de máscara."""
        ...

    def format(self) -> str:
        """Devolve o valor com a máscara canônica aplicada, quando ele cabe nela."""
        ...


class AbstractValidatableDocument(ABC):
    """Implementação base dos validadores de documento.

    As subclasses implementam :meth:`_do_validate` com a regra do documento,
    devolvendo ``None`` quando o valor é válido ou o :class:`ReasonCode` que se
    aplica. Esta classe cuida das listas de permissão e de bloqueio, dos metadados e
    do fluxo de validate / is_valid / validate_or_fail. Todo pacote de documento da
    Capibr a estende, como em TypeScript e PHP.
    """

    def __init__(self, value: str) -> None:
        """Guarda ``value`` como foi recebido.

        O Python não impõe a anotação de tipo, então um valor que não é ``str``
        (``None``, um número) vira um valor vazio e é sempre ``invalid_format``, sem
        lançar exceção, como no pacote TypeScript.
        """
        self._is_string = isinstance(value, str)
        self._raw = value if isinstance(value, str) else ""
        self._deny_list: list[str] = []
        self._allow_list: list[str] = []

    def raw(self) -> str:
        """Devolve o valor de entrada como foi recebido."""
        return self._raw

    def strip(self) -> str:
        """Devolve o valor canônico, sem nenhum caractere de máscara."""
        return self._sanitize(self._raw)

    def format(self) -> str:
        """Devolve o valor com a máscara canônica aplicada, quando ele cabe nela.

        Serve só para exibir e não valida. Delega a :meth:`_mask`, que devolve o valor
        sem máscara intacto quando ele não cabe na máscara.
        """
        return self._mask(self._sanitize(self._raw))

    def deny_list(self: _Doc, values: Iterable[str]) -> _Doc:
        """Rejeita os valores dados, seja qual for o dígito verificador (ignora a máscara).

        Lança ``TypeError`` para uma ``str`` solta, que viraria uma lista de caracteres.
        """
        self._deny_list = _entries(values)
        return self

    def allow_list(self: _Doc, values: Iterable[str]) -> _Doc:
        """Aceita os valores dados, seja qual for o dígito verificador (ignora a máscara).

        Lança ``TypeError`` para uma ``str`` solta, que viraria uma lista de caracteres.
        """
        self._allow_list = _entries(values)
        return self

    def validate(self) -> ValidationResult:
        """Valida o valor atual e devolve o resultado detalhado."""
        normalized = self._sanitize(self._raw)

        # Um valor que não é str nunca é documento, digam o que disserem as listas.
        if not self._is_string:
            return ValidationResult.failure(ReasonCode.INVALID_FORMAT, normalized)

        # A lista de permissão vence tudo, inclusive o dígito verificador. O valor foi
        # aceito à força por quem chamou, não provado como documento bem formado, então
        # não há metadados (_extract_meta() supõe um formato já validado).
        if self._is_allowed(self._raw):
            return ValidationResult.success(normalized)

        if self._is_denied(self._raw):
            return ValidationResult.failure(ReasonCode.DENIED, normalized)

        reason = self._do_validate()
        if reason is not None:
            return ValidationResult.failure(reason, normalized)

        return ValidationResult.success(normalized, self._extract_meta(normalized))

    def is_valid(self) -> bool:
        """Atalho booleano de :meth:`validate`: verdadeiro quando o valor é válido."""
        return self.validate().valid

    def validate_or_fail(self) -> None:
        """Valida ou lança um :class:`ValidationError` com o motivo."""
        result = self.validate()
        if result.reason is not None:
            raise ValidationError(self._document_name(), result.reason, result.normalized)

    @abstractmethod
    def _do_validate(self) -> ReasonCode | None:
        """Validação própria do documento.

        Devolve ``None`` quando o valor é válido ou, se não for, o motivo que se aplica
        (na ordem de precedência de :class:`ReasonCode`).
        """

    @abstractmethod
    def _document_name(self) -> str:
        """Identificador curto do tipo de documento, usado nas exceções ("cpf", "cnpj").

        Deve ser igual ao das versões TypeScript e PHP.
        """

    def _extract_meta(self, normalized: str) -> DocumentMeta | None:
        """Extrai os metadados de um valor válido e normalizado. Padrão: nenhum metadado."""
        return None

    def _sanitize(self, value: str) -> str:
        """Normaliza um valor para comparar e validar.

        Padrão: remove todo caractere que não é dígito ASCII. Uma classe "não dígito"
        com Unicode manteria outros dígitos (arábico-índicos, de largura total), que o
        TypeScript e o PHP removem. Os validadores cujo formato mantém letras (CNPJ
        alfanumérico, placa Mercosul) sobrescrevem este método.
        """
        return re.sub(r"[^0-9]", "", value)

    def _mask(self, stripped: str) -> str:
        """Aplica a máscara canônica do documento a um valor já sem máscara.

        Padrão: nenhuma máscara. Os validadores com máscara sobrescrevem este método e
        devem devolver a entrada intacta quando ela não cabe na máscara.
        """
        return stripped

    def _is_denied(self, value: str) -> bool:
        """Compara com a lista de bloqueio sem máscara: os dois lados são normalizados antes."""
        return self._in_list(value, self._deny_list)

    def _is_allowed(self, value: str) -> bool:
        """Compara com a lista de permissão sem máscara: os dois lados são normalizados antes."""
        return self._in_list(value, self._allow_list)

    def _in_list(self, value: str, entries: list[str]) -> bool:
        """Verdadeiro quando alguma entrada ``str`` normaliza para o mesmo que ``value``."""
        target = self._sanitize(value)
        return any(isinstance(e, str) and self._sanitize(e) == target for e in entries)


def _entries(values: Iterable[str]) -> list[str]:
    """Copia as entradas de uma lista; uma ``str`` solta é um erro de tipo.

    Uma ``str`` também é um ``Iterable[str]``, então ``list("52998224725")`` daria um
    caractere por entrada, e um valor de um dígito só passaria a casar com a lista. O
    TypeScript e o PHP também recusam uma string no lugar da lista.
    """
    if isinstance(values, str):
        raise TypeError("the list takes an iterable of values, not a single str")
    return list(values)
