"""The payment card number validator."""

from __future__ import annotations

import re
from typing import Literal

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

CardBrand = Literal["visa", "mastercard", "amex", "elo", "hipercard"]
"""Card brands that :meth:`Cartao.generate` can produce."""

BRAND_RULES: tuple[tuple[str, tuple[re.Pattern[str], ...]], ...] = (
    (
        "elo",
        (
            re.compile("401178|401179|431274|438935|451416|457393|457631|457632|504175"),
            re.compile("627780|636297|636368"),
            re.compile("506699|5067[0-6][0-9]|50677[0-8]"),
            re.compile("509"),
            re.compile("65003[1-3]|65003[5-9]|6500[45][0-9]"),
            re.compile("65040[5-9]|6504[1-3][0-9]|65048[5-9]|65049[0-9]|6505[0-2][0-9]|65053[0-8]"),
            re.compile(
                "65054[1-9]|6505[5-8][0-9]|65059[0-8]|6507[0-6][0-9]|65077[0-8]|65081[0-9]"
                "|6508[2-8][0-9]"
            ),
            re.compile("65165[2-9]|6516[6-7][0-9]|65500[0-9]|6550[1-4][0-9]|65505[0-8]"),
        ),
    ),
    (
        "hipercard",
        (re.compile("384100|384140|384160|606282|637095|637568|637599|637609|637612"),),
    ),
    ("amex", (re.compile("3[47]"),)),
    ("visa", (re.compile("4"),)),
    ("mastercard", (re.compile("5[1-5]|222[1-9]|22[3-9][0-9]|2[3-6]|27[01][0-9]|2720"),)),
)
"""Brand detection by BIN, evaluated in order, each pattern matched at the start.

Elo and Hipercard come before Visa, Mastercard and Amex because their ranges start
with 4, 5 or 6 and would otherwise be shadowed. The patterns only see a validated
number (8 digits or more), so a range is written with as few digits as tell it
apart: '509' stands for 509000-509999 and '2[3-6]' for 2300-2699.
"""

DOUBLED: tuple[int, ...] = (0, 2, 4, 6, 8, 1, 3, 5, 7, 9)
"""Luhn's doubled value of each digit: 2 x d, minus 9 when that is above 9."""

GENERATE_BRANDS: dict[str, tuple[tuple[str, ...], int]] = {
    "visa": (("47", "48", "49"), 16),
    "mastercard": (("51", "52", "53", "54"), 16),
    "amex": (("34", "37"), 15),
    "elo": (("636368", "504175", "627780"), 16),
    "hipercard": (("606282", "637095"), 16),
}
"""Generator layout per brand: the BIN prefixes and the total length.

The prefixes are picked so the BIN rules always detect the intended brand (no Visa
prefix overlaps an Elo range, and no prefix is a single repeated digit).
"""


class Cartao(AbstractValidatableDocument):
    """Validates payment card numbers (PAN) with the Luhn algorithm (Mod-10, ISO/IEC 7812).

    Validation is integrity-only: it proves the number is well-formed and passes the
    check digit, not that the card exists, is active or was issued. ``meta.brand`` is
    a best-effort BIN heuristic that can drift as issuers change ranges; do not rely
    on it for authorization.
    """

    @staticmethod
    def generate(brand: CardBrand = "visa", *, formatted: bool = False) -> str:
        """Generates a test card number that passes Luhn and whose BIN is detected as ``brand``.

        For fixtures only: it is not a real card. ``formatted`` groups the digits as
        printed on the card. Raises :class:`ValueError` when ``brand`` is not one of
        the :data:`CardBrand` values.
        """
        layout = GENERATE_BRANDS.get(brand) if isinstance(brand, str) else None
        if layout is None:
            raise ValueError(f"Unknown card brand: {brand}")

        prefixes, length = layout
        body = random_digits(length - 1, prefixes[random_int(0, len(prefixes) - 1)])
        value = f"{body}{_luhn_digit(body)}"
        return Cartao(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cartao"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # ISO/IEC 7812 allows 8 to 19 digits.
        if not 8 <= len(digits) <= 19:
            return ReasonCode.WRONG_LENGTH

        # One digit repeated (all zeros, for instance) can pass Luhn but is never a real
        # PAN, consistent with the other document validators.
        if len(set(digits)) == 1:
            return ReasonCode.KNOWN_INVALID

        return None if _luhn_sum(digits) % 10 == 0 else ReasonCode.BAD_CHECK_DIGIT

    def _mask(self, stripped: str) -> str:
        """Groups the digits the way they are printed on the card.

        4-6-5 for a 15-digit American Express (34, 37), 4-6-4 for a 14-digit Diners
        Club (30, 36, 38), and groups of four for anything else from 12 to 19 digits.
        Shorter or longer values are returned unchanged.
        """
        if re.fullmatch("3[47][0-9]{13}|3[068][0-9]{12}", stripped):
            return f"{stripped[:4]} {stripped[4:10]} {stripped[10:]}"
        if re.fullmatch("[0-9]{12,19}", stripped):
            return " ".join(re.findall("[0-9]{1,4}", stripped))
        return stripped

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Best-effort card brand inferred from the BIN; ``brand`` is None when no rule matches."""
        for brand, patterns in BRAND_RULES:
            if any(pattern.match(normalized) for pattern in patterns):
                return DocumentMeta(brand=brand)
        return DocumentMeta()


def _luhn_digit(body: str) -> int:
    """The check digit that makes ``body`` followed by it pass Luhn.

    A trailing 0 stands in for the check digit: it adds nothing to the sum and shifts
    the doubling onto the digits of ``body`` as the check digit will.
    """
    return (10 - _luhn_sum(f"{body}0") % 10) % 10


def _luhn_sum(digits: str) -> int:
    """Luhn weighted sum from the rightmost digit, doubling every second digit.

    The rightmost digit (the check digit) is kept as is, the one before it is doubled,
    and so on; a doubled digit above 9 loses 9 (see :data:`DOUBLED`).
    """
    return sum(
        DOUBLED[int(char)] if i % 2 else int(char) for i, char in enumerate(reversed(digits))
    )
