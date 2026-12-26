"""Os objetos de valor de resultado e de metadados devolvidos por ``validate()``."""

from __future__ import annotations

from dataclasses import dataclass

from capibr.core._reason import ReasonCode


@dataclass(frozen=True)
class DocumentMeta:
    """Metadados extraídos de um documento válido, sem rede, do próprio número.

    Todo campo vale ``None`` por padrão e só os que fazem sentido para o documento
    recebem valor (``uf`` no CPF, ``type`` no CNS e assim por diante). Os campos são
    os do ``DocumentMeta`` do TypeScript e do PHP; os atributos estão em snake_case e
    :meth:`to_dict` dá as chaves em camelCase das outras linguagens (e de ``spec/``).
    """

    uf: str | None = None
    """Unidade federativa, por exemplo 'SP' (região fiscal do CPF, IE)."""

    type: str | None = None
    """Subtipo do documento, por exemplo 'definitive' ou 'provisional' no CNS."""

    brand: str | None = None
    """Bandeira do cartão deduzida do BIN (sem garantia), por exemplo 'visa'."""

    key_type: str | None = None
    """Tipo da chave PIX: 'cpf', 'cnpj', 'email', 'phone' ou 'evp'."""

    is_head_office: bool | None = None
    """CNPJ: se é a matriz, e não uma filial."""

    is_alphanumeric: bool | None = None
    """CNPJ: se o número usa o formato alfanumérico."""

    pattern: str | None = None
    """Padrão da placa: 'mercosul' ou 'old'."""

    def to_dict(self) -> dict[str, str | bool | None]:
        """Todos os campos, com as chaves em camelCase do objeto TypeScript e de ``spec/``."""
        return {
            "uf": self.uf,
            "type": self.type,
            "brand": self.brand,
            "keyType": self.key_type,
            "isHeadOffice": self.is_head_office,
            "isAlphanumeric": self.is_alphanumeric,
            "pattern": self.pattern,
        }


@dataclass(frozen=True)
class ValidationResult:
    """Resultado detalhado de uma validação.

    No sucesso, ``valid`` é verdadeiro, ``reason`` é ``None`` e ``meta`` pode trazer os
    metadados extraídos. Na falha, ``valid`` é falso, ``reason`` traz a causa legível
    por máquina e ``meta`` é ``None``. ``normalized`` é sempre a forma canônica
    normalizada da entrada, válida ou não.

    Espelha o ``ValidationResult`` do TypeScript e do PHP.
    """

    valid: bool
    reason: ReasonCode | None
    normalized: str
    meta: DocumentMeta | None = None

    @classmethod
    def success(cls, normalized: str, meta: DocumentMeta | None = None) -> ValidationResult:
        """Um resultado válido (``ValidationResult::valid()`` no PHP)."""
        return cls(True, None, normalized, meta)

    @classmethod
    def failure(cls, reason: ReasonCode, normalized: str) -> ValidationResult:
        """Um resultado inválido, nunca com metadados (``ValidationResult::invalid()`` no PHP)."""
        return cls(False, reason, normalized)

    def to_dict(self) -> dict[str, object]:
        """O resultado como dados simples, no formato do objeto TypeScript."""
        return {
            "valid": self.valid,
            "reason": None if self.reason is None else self.reason.value,
            "normalized": self.normalized,
            "meta": None if self.meta is None else self.meta.to_dict(),
        }
