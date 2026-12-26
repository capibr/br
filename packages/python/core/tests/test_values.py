from __future__ import annotations

import dataclasses

import pytest

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


class TestReasonCode:
    def test_members_are_their_codes(self) -> None:
        code: str = ReasonCode.INVALID_FORMAT
        assert code == "invalid_format"
        assert ReasonCode("denied") is ReasonCode.DENIED
        assert str(ReasonCode.BAD_CHECK_DIGIT) == "bad_check_digit"
        assert f"{ReasonCode.KNOWN_INVALID}" == "known_invalid"

    def test_has_the_six_codes(self) -> None:
        assert [c.name for c in ReasonCode] == [
            "INVALID_FORMAT",
            "WRONG_LENGTH",
            "BAD_CHECK_DIGIT",
            "UNKNOWN_UF",
            "KNOWN_INVALID",
            "DENIED",
        ]


class TestDocumentMeta:
    def test_every_field_defaults_to_none(self) -> None:
        assert DocumentMeta().to_dict() == {
            "uf": None,
            "type": None,
            "brand": None,
            "keyType": None,
            "isHeadOffice": None,
            "isAlphanumeric": None,
            "pattern": None,
        }

    def test_to_dict_uses_the_camel_case_keys(self) -> None:
        meta = DocumentMeta(
            uf="SP",
            type="definitive",
            brand="visa",
            key_type="email",
            is_head_office=True,
            is_alphanumeric=False,
            pattern="mercosul",
        )
        assert meta.to_dict() == {
            "uf": "SP",
            "type": "definitive",
            "brand": "visa",
            "keyType": "email",
            "isHeadOffice": True,
            "isAlphanumeric": False,
            "pattern": "mercosul",
        }

    def test_is_frozen_and_compared_by_value(self) -> None:
        meta = DocumentMeta(uf="SP")
        assert meta == DocumentMeta(uf="SP")
        assert meta != DocumentMeta(uf="RJ")
        with pytest.raises(dataclasses.FrozenInstanceError):
            meta.uf = "RJ"  # type: ignore[misc]


class TestValidationResult:
    def test_success(self) -> None:
        meta = DocumentMeta(uf="SP")
        assert ValidationResult.success("123", meta) == ValidationResult(True, None, "123", meta)
        assert ValidationResult.success("123") == ValidationResult(True, None, "123", None)

    def test_failure(self) -> None:
        assert ValidationResult.failure(ReasonCode.DENIED, "9") == ValidationResult(
            False, ReasonCode.DENIED, "9", None
        )

    def test_meta_defaults_to_none(self) -> None:
        assert ValidationResult(True, None, "1").meta is None

    def test_to_dict(self) -> None:
        assert ValidationResult.success("1", DocumentMeta(uf="SP")).to_dict() == {
            "valid": True,
            "reason": None,
            "normalized": "1",
            "meta": DocumentMeta(uf="SP").to_dict(),
        }
        assert ValidationResult.failure(ReasonCode.WRONG_LENGTH, "1").to_dict() == {
            "valid": False,
            "reason": "wrong_length",
            "normalized": "1",
            "meta": None,
        }

    def test_is_frozen(self) -> None:
        with pytest.raises(dataclasses.FrozenInstanceError):
            ValidationResult.success("1").valid = False  # type: ignore[misc]


class TestValidationError:
    def test_carries_the_structured_context(self) -> None:
        error = ValidationError("cpf", ReasonCode.BAD_CHECK_DIGIT, "52998224724")
        assert error.document == "cpf"
        assert error.reason is ReasonCode.BAD_CHECK_DIGIT
        assert error.normalized == "52998224724"
        assert str(error) == "cpf: bad_check_digit"
        assert error.args == ("cpf: bad_check_digit",)

    def test_is_a_value_error_also_named_validation_exception(self) -> None:
        assert ValidationException is ValidationError
        assert issubclass(ValidationError, ValueError)
