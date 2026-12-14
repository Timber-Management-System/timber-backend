package lk.timbertrack.admin.fr57_master_data.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one admin.species row. Secret columns are never included. */
public record SpeciesResponse(
        Long id,
        String code,
        String commonName,
        String scientificName,
        String localName,
        BigDecimal densityKgM3,
        JsonNode gradeRules,
        Boolean active,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
