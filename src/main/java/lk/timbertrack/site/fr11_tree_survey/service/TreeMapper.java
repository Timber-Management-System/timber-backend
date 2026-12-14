package lk.timbertrack.site.fr11_tree_survey.service;

import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeRequest;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeResponse;
import lk.timbertrack.site.fr11_tree_survey.domain.Tree;

/** Plain Java mapping between Tree and its DTOs. Add a field here when you add a column. */
public final class TreeMapper {

    private TreeMapper() {
    }

    public static TreeResponse toResponse(Tree e) {
        return new TreeResponse(
                e.getId(),
                e.getTagNo(),
                e.getLotId(),
                e.getSpeciesId(),
                e.getGirthCm(),
                e.getHeightM(),
                e.getEstVolumeM3(),
                e.getLatitude(),
                e.getLongitude(),
                e.getCondition(),
                e.getIsProtected(),
                e.getStatus(),
                e.getSurveyedOn(),
                e.getSurveyedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TreeRequest r, Tree e) {
        if (r.tagNo() != null) {
            e.setTagNo(r.tagNo());
        }
        if (r.lotId() != null) {
            e.setLotId(r.lotId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.girthCm() != null) {
            e.setGirthCm(r.girthCm());
        }
        if (r.heightM() != null) {
            e.setHeightM(r.heightM());
        }
        if (r.estVolumeM3() != null) {
            e.setEstVolumeM3(r.estVolumeM3());
        }
        if (r.latitude() != null) {
            e.setLatitude(r.latitude());
        }
        if (r.longitude() != null) {
            e.setLongitude(r.longitude());
        }
        if (r.condition() != null) {
            e.setCondition(r.condition());
        }
        if (r.isProtected() != null) {
            e.setIsProtected(r.isProtected());
        }
        if (r.surveyedOn() != null) {
            e.setSurveyedOn(r.surveyedOn());
        }
        if (r.surveyedBy() != null) {
            e.setSurveyedBy(r.surveyedBy());
        }
    }
}
