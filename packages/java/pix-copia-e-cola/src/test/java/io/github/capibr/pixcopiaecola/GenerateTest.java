package io.github.capibr.pixcopiaecola;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import io.github.capibr.pix.PixKeyType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GenerateTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    @Test
    void generatesValidCodesForEachKeyType() {
        for (PixKeyType type : PixKeyType.values()) {
            for (int i = 0; i < 50; i++) {
                PixCopiaEColaInfo info =
                        PixCopiaECola.parse(PixCopiaECola.generate(type)).orElseThrow();
                assertEquals(type, info.keyType());
                assertTrue(info.txid().matches("CAPIBR[0-9]{10}"), info.txid());
            }
        }
        assertEquals(
                PixKeyType.EVP,
                PixCopiaECola.parse(PixCopiaECola.generate()).orElseThrow().keyType());
    }

    @Test
    void drawsTheAmountAndTheTxidFromTheirRanges() {
        List<List<Integer>> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return min;
        });
        assertEquals(
                "00020126580014br.gov.bcb.pix013600000000-0000-4000-8000-00000000000052040000530398654040.015802BR5913FULANO DE TAL6008BRASILIA62200516CAPIBR0000000000630423FA",
                PixCopiaECola.generate());
        assertEquals(List.of(1, 1_000_000), calls.get(calls.size() - 11));
        RandomSource.useSource((min, max) -> max);
        assertEquals(
                "00020126450014br.gov.bcb.pix0123pix99999999@example.com520400005303986540810000.005802BR5913FULANO DE TAL6008BRASILIA62200516CAPIBR99999999996304143A",
                PixCopiaECola.generate(PixKeyType.EMAIL));
    }

    @Test
    void throwsForANullKeyType() {
        assertThrows(IllegalArgumentException.class, () -> PixCopiaECola.generate(null));
    }
}
