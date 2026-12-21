package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * POST /field-capture/entries: one entry from the offline capture page, sent when the phone is back online.
 *
 * @param clientId  the phone's id for the entry; sending it again returns the first answer and never saves twice
 * @param kind      TREE_SURVEY, FELLING_LOG or LOG_TAG
 * @param recordId  the phone's reference: a temporary tree id (TMP-0007) for a survey, the log id (LG-0236) for a log or tag
 * @param siteId    the lot the entry was made on (the id from GET /field-capture/reference)
 * @param permitRef the lot's felling permit number, as the phone saw it
 * @param savedAt   when the entry was saved on the phone
 * @param data      TREE_SURVEY: speciesCode, girthCm, heightM, volumeM3, gps {lat, lng}.
 *                  FELLING_LOG: treeId (the tree's tag), speciesCode, lengthM, midGirthCm, volumeM3, gps.
 *                  LOG_TAG: tagCode, treeId.
 * @param photo     optional photo of a surveyed tree, as a data URL (PNG, JPEG or WEBP)
 */
public record CaptureEntryRequest(
        @NotBlank @Size(max = 100) String clientId,
        @NotBlank @Pattern(regexp = "TREE_SURVEY|FELLING_LOG|LOG_TAG", message = "must be TREE_SURVEY, FELLING_LOG or LOG_TAG") String kind,
        @NotBlank @Size(max = 64) String recordId,
        @Size(max = 64) String siteId,
        @Size(max = 64) String permitRef,
        Instant savedAt,
        @NotNull JsonNode data,
        @Size(max = 8_000_000) String photo) {
}
