package lk.timbertrack.sawmill.fr24_log_receiving.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService.CurrentVolumeSettings;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator.Formula;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;
import org.junit.jupiter.api.Test;

class ReceiptVolumeTest {

    @Test
    void smalianUsesBothEnds() {
        TimberLogResponse log = log(new BigDecimal("40.0"), null, new BigDecimal("60.0"), null);
        assertEquals(new BigDecimal("0.408"), ReceiptVolume.calculate(log, settings(Formula.SMALIAN)));
    }

    @Test
    void huberUsesMidGirth() {
        TimberLogResponse log = log(null, new BigDecimal("157.1"), null, null);
        assertEquals(new BigDecimal("0.393"), ReceiptVolume.calculate(log, settings(Formula.HUBER)));
    }

    @Test
    void newtonUsesAllThreeDiameters() {
        TimberLogResponse log = log(new BigDecimal("40.0"), new BigDecimal("157.1"), new BigDecimal("60.0"), null);
        assertEquals(new BigDecimal("0.398"), ReceiptVolume.calculate(log, settings(Formula.NEWTON)));
    }

    @Test
    void rejectsMissingMeasurement() {
        TimberLogResponse log = log(null, null, new BigDecimal("60.0"), null);
        assertThrows(ApiException.class, () -> ReceiptVolume.calculate(log, settings(Formula.SMALIAN)));
    }

    @Test
    void keepsTheRegisteredVolumeOfALogTaggedByItsMiddleDiameter() {
        TimberLogResponse log = log(null, new BigDecimal("163.4"), null, new BigDecimal("0.849"));
        assertEquals(new BigDecimal("0.849"), ReceiptVolume.calculate(log, settings(Formula.SMALIAN)));
        assertEquals(new BigDecimal("0.849"), ReceiptVolume.calculate(log, settings(Formula.NEWTON)));
    }

    @Test
    void rejectsInconsistentRegisteredVolume() {
        TimberLogResponse log = log(new BigDecimal("40.0"), null, new BigDecimal("60.0"), new BigDecimal("0.800"));
        assertThrows(ApiException.class, () -> ReceiptVolume.calculate(log, settings(Formula.SMALIAN)));
    }

    @Test
    void rejectsPrecisionThatCannotBeStored() {
        TimberLogResponse log = log(new BigDecimal("40.0"), null, new BigDecimal("60.0"), null);
        CurrentVolumeSettings unsupported = new CurrentVolumeSettings(Formula.SMALIAN, "UNDER_BARK", "CM", 4, "WASTAGE");
        assertThrows(ApiException.class, () -> ReceiptVolume.calculate(log, unsupported));
    }

    private CurrentVolumeSettings settings(Formula method) {
        return new CurrentVolumeSettings(method, "UNDER_BARK", "CM", 3, "WASTAGE");
    }

    private TimberLogResponse log(BigDecimal small, BigDecimal girth, BigDecimal large, BigDecimal volume) {
        return new TimberLogResponse(10L, "LOG-10", 20L, 30L, new BigDecimal("2.00"),
                small, large, girth, volume, "A", null, "IN_TRANSIT", 0L, null, null, null, null);
    }
}
