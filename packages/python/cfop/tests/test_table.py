"""Testes da tabela embutida: contagens e linhas conhecidas da fonte."""

from __future__ import annotations

from collections import Counter

from capibr.cfop._table import TABLE


def test_has_the_619_entries() -> None:
    assert len(TABLE) == 619
    assert Counter(entry.code[0] for entry in TABLE) == {
        "1": 131,
        "2": 125,
        "3": 32,
        "5": 154,
        "6": 149,
        "7": 28,
    }


def test_counts_the_indicators() -> None:
    assert sum(entry.allowed_in_nfe for entry in TABLE) == 585
    assert sum(entry.communication for entry in TABLE) == 15
    assert sum(entry.transport for entry in TABLE) == 23
    assert sum(entry.goods_return for entry in TABLE) == 105
    assert sum(entry.shipment_return for entry in TABLE) == 64
    assert sum(entry.annulment for entry in TABLE) == 18
    assert sum(entry.shipment for entry in TABLE) == 52
    assert sum(entry.fuel_indicator == 1 for entry in TABLE) == 16
    assert sum(entry.fuel_indicator == 2 for entry in TABLE) == 47
    assert sum(entry.fuel for entry in TABLE) == 63
    assert sum(entry.ibs_cbs_only_taxpayer for entry in TABLE) == 72
    assert sum(entry.end_date is not None for entry in TABLE) == 0
    assert sum(entry.start_date.isoformat() != "2006-01-01" for entry in TABLE) == 59


def test_keeps_each_entry_consistent() -> None:
    for entry in TABLE:
        assert entry.formatted == f"{entry.code[0]}.{entry.code[1:]}"
        assert entry.direction == ("entry" if int(entry.code[0]) < 5 else "exit")
        assert entry.fuel is (entry.fuel_indicator != 0)
