package lk.timbertrack.sawmill.fr25_processing_orders.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rectangular planned timber volume: metres × millimetres × millimetres × pieces. */
public final class PlannedOutputVolume {

    private PlannedOutputVolume() {
    }

    public static BigDecimal calculate(BigDecimal lengthM, BigDecimal widthMm, BigDecimal thicknessMm, Integer quantity) {
        if (lengthM == null || lengthM.signum() <= 0 || widthMm == null || widthMm.signum() <= 0
                || thicknessMm == null || thicknessMm.signum() <= 0 || quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("Enter positive dimensions and quantity.");
        }
        return normalize(lengthM.multiply(widthMm).multiply(thicknessMm)
                .multiply(BigDecimal.valueOf(quantity)).movePointLeft(6));
    }

    public static BigDecimal normalize(BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException("Volume must be positive.");
        }
        BigDecimal rounded = value.setScale(3, RoundingMode.HALF_UP);
        if (rounded.signum() <= 0 || rounded.precision() > 12) {
            throw new IllegalArgumentException("Volume is outside the supported m³ range.");
        }
        return rounded;
    }
}
