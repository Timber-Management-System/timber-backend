package lk.timbertrack.site.fr11_tree_survey.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one site.trees row. Secret columns are never included. */
public record TreeResponse(
        Long id,
        String tagNo,
        Long lotId,
        Long speciesId,
        BigDecimal girthCm,
        BigDecimal heightM,
        BigDecimal estVolumeM3,
        BigDecimal latitude,
        BigDecimal longitude,
        String condition,
        Boolean isProtected,
        String status,
        LocalDate surveyedOn,
        Long surveyedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
