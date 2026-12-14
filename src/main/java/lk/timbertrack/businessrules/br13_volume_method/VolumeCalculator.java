package lk.timbertrack.businessrules.br13_volume_method;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * BR-13 volume method: log volume in m3 by Smalian, Huber or Newton, rounded HALF_UP (3 decimal places by default).
 * Diameters are in cm, length in m. Use {@link #diameterFromGirth} when you measured the girth (circumference).
 * Approved volume settings are locked: change them by approving a new row, never by editing.
 */
public final class VolumeCalculator {

    public enum Formula { SMALIAN, HUBER, NEWTON }

    public static final int DEFAULT_SCALE = 3;

    private VolumeCalculator() {
    }

    /**
     * @param smallEndCm small-end diameter (Smalian, Newton)
     * @param midCm mid diameter (Huber, Newton)
     * @param largeEndCm large-end diameter (Smalian, Newton)
     */
    public static BigDecimal volumeM3(Formula formula, BigDecimal lengthM, BigDecimal smallEndCm, BigDecimal midCm,
            BigDecimal largeEndCm, int scale) {
        double length = lengthM.doubleValue();
        double result = switch (formula) {
            case SMALIAN -> length * (area(smallEndCm) + area(largeEndCm)) / 2.0;
            case HUBER -> length * area(midCm);
            case NEWTON -> length * (area(smallEndCm) + 4.0 * area(midCm) + area(largeEndCm)) / 6.0;
        };
        return BigDecimal.valueOf(result).setScale(scale, RoundingMode.HALF_UP);
    }

    public static BigDecimal diameterFromGirth(BigDecimal girthCm) {
        return BigDecimal.valueOf(girthCm.doubleValue() / Math.PI);
    }

    /** Approved or retired settings cannot be edited (409 VOLUME_SETTINGS_LOCKED). */
    public static void checkEditable(String status) {
        if ("APPROVED".equals(status) || "RETIRED".equals(status)) {
            throw new BusinessRuleViolation(BusinessRuleCode.VOLUME_SETTINGS_LOCKED,
                    "approved volume settings are locked; create new settings and approve them");
        }
    }

    private static double area(BigDecimal diameterCm) {
        if (diameterCm == null) {
            throw new IllegalArgumentException("a diameter needed by this formula is missing");
        }
        double metres = diameterCm.doubleValue() / 100.0;
        return Math.PI * metres * metres / 4.0;
    }
}
