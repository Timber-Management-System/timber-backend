package lk.timbertrack.sawmill.fr25_processing_orders.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PlannedOutputVolumeTest {
    @Test
    void calculatesPlankVolume() {
        assertEquals(new BigDecimal("0.180"), PlannedOutputVolume.calculate(
                new BigDecimal("2.400"), new BigDecimal("150"), new BigDecimal("25"), 20));
    }

    @Test
    void calculatesBeamVolume() {
        assertEquals(new BigDecimal("0.120"), PlannedOutputVolume.calculate(
                new BigDecimal("2.400"), new BigDecimal("100"), new BigDecimal("100"), 5));
    }

    @Test
    void roundsHalfUpAtThreeDecimalPlaces() {
        assertEquals(new BigDecimal("0.002"), PlannedOutputVolume.normalize(new BigDecimal("0.0015")));
    }

    @Test
    void rejectsNonPositiveDimensions() {
        assertThrows(IllegalArgumentException.class, () -> PlannedOutputVolume.calculate(
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, 1));
    }

    @Test
    void rejectsInvalidQuantity() {
        assertThrows(IllegalArgumentException.class, () -> PlannedOutputVolume.calculate(
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, 0));
    }

    @Test
    void rejectsTooSmallAndTooLargeVolumes() {
        assertThrows(IllegalArgumentException.class, () -> PlannedOutputVolume.normalize(new BigDecimal("0.0001")));
        assertThrows(IllegalArgumentException.class, () -> PlannedOutputVolume.normalize(new BigDecimal("1000000000")));
    }
}
