package lk.timbertrack.site.fr11_tree_survey.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-11 Tree survey: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-11 developer. Read README.md in this folder first.
 */
@Service
public class TreeSurveyExtrasService {

    /**
     * POST /site-tree/trees/import
     * Import a survey CSV (one row per tree).
     * TODO(FR-11): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode importCsv(JsonNode body) {
        throw new NotImplementedYetException("FR-11", "POST /site-tree/trees/import");
    }
}
