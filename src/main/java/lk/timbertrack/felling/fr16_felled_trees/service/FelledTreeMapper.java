package lk.timbertrack.felling.fr16_felled_trees.service;

import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeRequest;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeResponse;
import lk.timbertrack.felling.fr16_felled_trees.domain.FelledTree;

/** Plain Java mapping between FelledTree and its DTOs. Add a field here when you add a column. */
public final class FelledTreeMapper {

    private FelledTreeMapper() {
    }

    public static FelledTreeResponse toResponse(FelledTree e) {
        return new FelledTreeResponse(
                e.getId(),
                e.getWorkOrderId(),
                e.getTreeId(),
                e.getSpeciesId(),
                e.getFelledOn(),
                e.getStumpDiamCm(),
                e.getTotalVolumeM3(),
                e.getLatitude(),
                e.getLongitude(),
                e.getClientUuid(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(FelledTreeRequest r, FelledTree e) {
        if (r.workOrderId() != null) {
            e.setWorkOrderId(r.workOrderId());
        }
        if (r.treeId() != null) {
            e.setTreeId(r.treeId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.felledOn() != null) {
            e.setFelledOn(r.felledOn());
        }
        if (r.stumpDiamCm() != null) {
            e.setStumpDiamCm(r.stumpDiamCm());
        }
        if (r.totalVolumeM3() != null) {
            e.setTotalVolumeM3(r.totalVolumeM3());
        }
        if (r.latitude() != null) {
            e.setLatitude(r.latitude());
        }
        if (r.longitude() != null) {
            e.setLongitude(r.longitude());
        }
        if (r.clientUuid() != null) {
            e.setClientUuid(r.clientUuid());
        }
    }
}
