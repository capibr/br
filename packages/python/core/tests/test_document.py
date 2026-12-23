from __future__ import annotations

from typing import Any, cast

import pytest

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    ValidatableDocument,
    ValidationError,
    ValidationResult,
)


class FixedDoc(AbstractValidatableDocument):
    """Um documento cuja verificação própria sempre responde ``reason``.

    ``_sanitize`` é a identidade, então os testes das listas usam palavras simples ('x', 'foo').
    """

    def __init__(self, value: str, reason: ReasonCode | None) -> None:
        super().__init__(value)
        self.reason = reason
        self.checked = 0

    def _document_name(self) -> str:
        return "test"

    def _sanitize(self, value: str) -> str:
        return value

    def _do_validate(self) -> ReasonCode | None:
        self.checked += 1
        return self.reason


class DigitsDoc(AbstractValidatableDocument):
    """Mantém ``_sanitize``, ``_mask`` e ``_extract_meta`` padrão."""

    def __init__(self, value: str, reason: ReasonCode | None = None) -> None:
        super().__init__(value)
        self.reason = reason

    def _document_name(self) -> str:
        return "digits"

    def _do_validate(self) -> ReasonCode | None:
        return self.reason


class MetaDoc(DigitsDoc):
    def _extract_meta(self, normalized: str) -> DocumentMeta:
        return DocumentMeta(type=f"len-{len(normalized)}")

    def _mask(self, stripped: str) -> str:
        return f"<{stripped}>"


def test_raw_is_kept_unchanged() -> None:
    assert FixedDoc("  X-123  ", None).raw() == "  X-123  "


def test_validate_runs_the_document_check_when_the_lists_are_empty() -> None:
    assert FixedDoc("ok", None).validate() == ValidationResult(True, None, "ok", None)
    assert FixedDoc("no", ReasonCode.WRONG_LENGTH).validate() == ValidationResult(
        False, ReasonCode.WRONG_LENGTH, "no", None
    )


def test_is_valid_is_the_boolean_shortcut() -> None:
    assert FixedDoc("ok", None).is_valid() is True
    assert FixedDoc("no", ReasonCode.BAD_CHECK_DIGIT).is_valid() is False


def test_an_allow_listed_value_is_valid_without_meta_or_check() -> None:
    doc = MetaDoc("12", ReasonCode.BAD_CHECK_DIGIT).allow_list(["12"])
    assert doc.validate() == ValidationResult(True, None, "12", None)


def test_the_allow_list_skips_the_document_check() -> None:
    doc = FixedDoc("x", ReasonCode.BAD_CHECK_DIGIT).allow_list(["x"])
    assert doc.validate().valid is True
    assert doc.checked == 0


def test_a_deny_listed_value_is_denied_without_the_check() -> None:
    doc = FixedDoc("y", None).deny_list(["y"])
    assert doc.validate() == ValidationResult(False, ReasonCode.DENIED, "y", None)
    assert doc.checked == 0


def test_the_allow_list_wins_over_the_deny_list() -> None:
    assert FixedDoc("z", ReasonCode.BAD_CHECK_DIGIT).deny_list(["z"]).allow_list(["z"]).is_valid()


def test_lists_compare_after_sanitizing_both_sides() -> None:
    assert (
        DigitsDoc("529.982.247-25", ReasonCode.BAD_CHECK_DIGIT)
        .allow_list(["52998224725"])
        .is_valid()
    )
    assert (
        DigitsDoc("52998224725").deny_list(["529.982.247-25"]).validate().reason
        is ReasonCode.DENIED
    )


def test_lists_that_do_not_hold_the_value_change_nothing() -> None:
    assert FixedDoc("a", None).deny_list(["b"]).is_valid() is True
    assert FixedDoc("a", ReasonCode.BAD_CHECK_DIGIT).allow_list(["b"]).is_valid() is False


def test_lists_compare_strings_exactly() -> None:
    assert FixedDoc("1", ReasonCode.BAD_CHECK_DIGIT).allow_list(["01", "1.0"]).is_valid() is False
    assert FixedDoc("1", None).deny_list(["01", "1.0"]).is_valid() is True


def test_list_entries_that_are_not_str_are_ignored() -> None:
    entries = cast(Any, [1, None, b"1"])
    assert FixedDoc("1", ReasonCode.BAD_CHECK_DIGIT).allow_list(entries).is_valid() is False
    assert FixedDoc("1", None).deny_list(entries).is_valid() is True
    mixed = cast(Any, [None, "1"])
    assert FixedDoc("1", ReasonCode.BAD_CHECK_DIGIT).allow_list(mixed).is_valid() is True


def test_lists_take_any_iterable_and_are_chainable_and_replaced() -> None:
    doc = FixedDoc("foo", ReasonCode.BAD_CHECK_DIGIT)
    assert doc.deny_list(iter(["a", "b"])).allow_list(("foo",)) is doc
    assert doc.validate().valid is True

    doc.allow_list([])
    assert doc.validate().reason is ReasonCode.BAD_CHECK_DIGIT

    doc.deny_list(["foo"])
    assert doc.validate().reason is ReasonCode.DENIED


def test_validate_or_fail_returns_none_when_valid() -> None:
    assert FixedDoc("ok", None).validate_or_fail() is None  # type: ignore[func-returns-value]
    white = FixedDoc("white", ReasonCode.BAD_CHECK_DIGIT).allow_list(["white"])
    assert white.validate_or_fail() is None  # type: ignore[func-returns-value]


def test_validate_or_fail_raises_with_the_context() -> None:
    with pytest.raises(ValidationError) as caught:
        FixedDoc("bad", ReasonCode.BAD_CHECK_DIGIT).validate_or_fail()
    assert caught.value.document == "test"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "bad"
    assert str(caught.value) == "test: bad_check_digit"


def test_validate_or_fail_raises_when_deny_listed() -> None:
    with pytest.raises(ValidationError, match=r"^test: denied$"):
        FixedDoc("black", None).deny_list(["black"]).validate_or_fail()


def test_default_sanitize_keeps_ascii_digits_only_and_mask_is_the_identity() -> None:
    doc = DigitsDoc(" 52a9.98-2 ")
    assert doc.strip() == "529982"
    assert doc.format() == "529982"
    assert doc.validate() == ValidationResult(True, None, "529982", None)


def test_default_sanitize_removes_other_unicode_digits() -> None:
    # Dígitos arábico-índicos e de largura total: o \\d do Python os manteria, TS e PHP não.
    assert DigitsDoc("1\u0663\uff122").strip() == "12"


def test_a_subclass_extract_meta_and_mask_are_used() -> None:
    doc = MetaDoc("1-2-3")
    assert doc.validate().meta == DocumentMeta(type="len-3")
    assert doc.format() == "<123>"
    assert doc.strip() == "123"


def test_a_value_that_is_not_a_str_is_invalid_format_whatever_the_lists_say() -> None:
    for value in (None, 52998224725, ["1"], b"1"):
        doc = DigitsDoc(cast(Any, value)).allow_list([""])
        assert doc.raw() == ""
        assert doc.strip() == ""
        assert doc.validate() == ValidationResult(False, ReasonCode.INVALID_FORMAT, "", None)


def test_satisfies_the_validatable_document_protocol() -> None:
    doc: ValidatableDocument = FixedDoc("ok", None)
    assert isinstance(doc, ValidatableDocument)
    assert not isinstance(object(), ValidatableDocument)


def test_the_base_class_is_abstract() -> None:
    with pytest.raises(TypeError):
        AbstractValidatableDocument("1")  # type: ignore[abstract]


@pytest.mark.parametrize("method", ["allow_list", "deny_list"])
def test_a_bare_str_is_not_taken_as_a_list(method: str) -> None:
    doc = DigitsDoc("5")
    message = r"^the list takes an iterable of values, not a single str$"
    with pytest.raises(TypeError, match=message):
        getattr(doc, method)("52998224725")
    assert doc.validate() == ValidationResult(True, None, "5", None)


def test_the_lists_take_any_iterable_and_keep_a_copy() -> None:
    values = ["5"]
    doc = DigitsDoc("5", ReasonCode.BAD_CHECK_DIGIT).allow_list(iter(values))
    values.clear()
    assert doc.is_valid()
    assert DigitsDoc("7").deny_list(v for v in ("7",)).validate().reason is ReasonCode.DENIED
