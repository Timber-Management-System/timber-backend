package lk.timbertrack.felling.fr17_log_tags.service;

import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogRequest;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;
import lk.timbertrack.felling.fr17_log_tags.domain.TimberLog;

/** Plain Java mapping between TimberLog and its DTOs. Add a field here when you add a column. */
public final class TimberLogMapper {

    private TimberLogMapper() {
    }

    public static TimberLogResponse toResponse(TimberLog e) {
        return new TimberLogResponse(
                e.getId(),
                e.getLogNo(),
                e.getFelledTreeId(),
                e.getSpeciesId(),
                e.getLengthM(),
                e.getSmallEndCm(),
                e.getLargeEndCm(),
                e.getMidGirthCm(),
                e.getVolumeM3(),
                e.getGrade(),
                e.getQrCode(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TimberLogRequest r, TimberLog e) {
        if (r.felledTreeId() != null) {
            e.setFelledTreeId(r.felledTreeId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.lengthM() != null) {
            e.setLengthM(r.lengthM());
        }
        if (r.smallEndCm() != null) {
            e.setSmallEndCm(r.smallEndCm());
        }
        if (r.largeEndCm() != null) {
            e.setLargeEndCm(r.largeEndCm());
        }
        if (r.midGirthCm() != null) {
            e.setMidGirthCm(r.midGirthCm());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.qrCode() != null) {
            e.setQrCode(r.qrCode());
        }
    }
}
