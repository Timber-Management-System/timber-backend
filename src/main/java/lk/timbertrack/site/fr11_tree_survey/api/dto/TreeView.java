package lk.timbertrack.site.fr11_tree_survey.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One surveyed tree, as the S-03.3 register shows it. {@code treeId} is the tag (TREE-yyyy-nnnnnn), {@code volume}
 * the estimated standing volume in m3 (BR-13 rounding), {@code photoFileId} is set once a photo file is uploaded.
 */
public record TreeView(
        String id,
        String treeId,
        String siteLotId,
        String siteLot,
        String species,
        boolean protectedSpecies,
        BigDecimal girth,
        BigDecimal height,
        BigDecimal volume,
        BigDecimal latitude,
        BigDecimal longitude,
        String photo,
        String photoFileId,
        String notes,
        String surveyedBy,
        Instant surveyedAt,
        String status,
        long version) {
}
