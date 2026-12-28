package lk.timbertrack.sawmill.fr24_log_receiving.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import lk.timbertrack.admin.fr57_master_data.service.VolumeSettingService.CurrentVolumeSettings;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;

/** Validates registered measurements and delegates the calculation to BR-13. */
final class ReceiptVolume {

    private ReceiptVolume() {
    }

    static BigDecimal calculate(TimberLogResponse log, CurrentVolumeSettings settings) {
        requirePositive(log.lengthM(), "length");
        // Field tagging (FR-16/17) measures one middle diameter only. Without end diameters there is nothing to
        // recalculate from, so the volume registered at tagging is the one received.
        if (log.smallEndCm() == null && log.largeEndCm() == null && positive(log.midGirthCm()) && positive(log.volumeM3())) {
            return log.volumeM3().setScale(VolumeCalculator.DEFAULT_SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal middle = null;
        if (settings.method() != VolumeCalculator.Formula.HUBER) {
            requirePositive(log.smallEndCm(), "small-end diameter");
            requirePositive(log.largeEndCm(), "large-end diameter");
        }
        if (settings.method() != VolumeCalculator.Formula.SMALIAN) {
            requirePositive(log.midGirthCm(), "mid girth");
            middle = VolumeCalculator.diameterFromGirth(log.midGirthCm());
        }

        // The registered fields are already in centimetres, and receipt volume has scale 3.
        int scale = settings.roundingScale();
        if (scale < 0 || scale > VolumeCalculator.DEFAULT_SCALE) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT,
                    "The approved volume precision does not fit the receipt database. Contact an administrator.");
        }

        BigDecimal volume = VolumeCalculator.volumeM3(settings.method(), log.lengthM(), log.smallEndCm(),
                middle, log.largeEndCm(), scale).setScale(VolumeCalculator.DEFAULT_SCALE);
        if (volume.signum() <= 0 || volume.precision() - volume.scale() > 9) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "The calculated volume is outside the supported range for a receipt.");
        }
        if (log.volumeM3() != null && log.volumeM3().compareTo(volume) != 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT,
                    "The registered log volume differs from the approved volume calculation: " + log.logNo());
        }
        return volume;
    }

    private static boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static void requirePositive(BigDecimal value, String measurement) {
        if (!positive(value)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "The registered log needs a positive " + measurement + ".");
        }
    }
}
