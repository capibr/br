"""Result and metadata value objects returned by ``validate()``."""

from __future__ import annotations

from dataclasses import dataclass

from capibr.core._reason import ReasonCode


@dataclass(frozen=True)
class DocumentMeta:
    """Metadata extracted from a valid document, offline, from the number itself.

    Every field defaults to ``None`` and only the fields meaningful to a given
    document carry a value (``uf`` for CPF, ``type`` for CNS and so on). The field
    set mirrors the TypeScript ``DocumentMeta`` and the PHP ``DocumentMeta``; the
    attributes are snake_case and :meth:`to_dict` gives the camelCase keys the
    other languages (and ``spec/``) use.
    """

    uf: str | None = None
    """Federative unit (state), e.g. 'SP' (CPF fiscal region, IE)."""

    type: str | None = None
    """Document subtype, e.g. CNS 'definitive' or 'provisional'."""

    brand: str | None = None
    """Card brand inferred from the BIN (best-effort), e.g. 'visa'."""

    key_type: str | None = None
    """PIX key type, e.g. 'cpf', 'cnpj', 'email', 'phone', 'evp'."""

    is_matriz: bool | None = None
    """CNPJ: whether it is a headquarters (matriz) rather than a branch."""

    is_alphanumeric: bool | None = None
    """CNPJ: whether the number uses the alphanumeric format."""

    pattern: str | None = None
    """Plate layout, e.g. 'mercosul' or 'old'."""

    def to_dict(self) -> dict[str, str | bool | None]:
        """Every field, under the camelCase key the TypeScript object and ``spec/`` use."""
        return {
            "uf": self.uf,
            "type": self.type,
            "brand": self.brand,
            "keyType": self.key_type,
            "isMatriz": self.is_matriz,
            "isAlphanumeric": self.is_alphanumeric,
            "pattern": self.pattern,
        }


@dataclass(frozen=True)
class ValidationResult:
    """Rich outcome of a validation.

    On success ``valid`` is true, ``reason`` is ``None`` and ``meta`` may carry
    extracted metadata. On failure ``valid`` is false, ``reason`` holds the
    machine-readable cause and ``meta`` is ``None``. ``normalized`` always reflects
    the sanitized canonical form of the input, valid or not.

    Mirrors the TypeScript ``ValidationResult`` and the PHP ``ValidationResult``.
    """

    valid: bool
    reason: ReasonCode | None
    normalized: str
    meta: DocumentMeta | None = None

    @classmethod
    def success(cls, normalized: str, meta: DocumentMeta | None = None) -> ValidationResult:
        """A valid result (``ValidationResult::valid()`` in PHP)."""
        return cls(True, None, normalized, meta)

    @classmethod
    def failure(cls, reason: ReasonCode, normalized: str) -> ValidationResult:
        """An invalid result, never with metadata (``ValidationResult::invalid()`` in PHP)."""
        return cls(False, reason, normalized)

    def to_dict(self) -> dict[str, object]:
        """The result as plain data, shaped like the TypeScript object."""
        return {
            "valid": self.valid,
            "reason": None if self.reason is None else self.reason.value,
            "normalized": self.normalized,
            "meta": None if self.meta is None else self.meta.to_dict(),
        }
