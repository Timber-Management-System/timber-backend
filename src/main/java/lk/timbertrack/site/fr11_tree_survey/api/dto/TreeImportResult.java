package lk.timbertrack.site.fr11_tree_survey.api.dto;

import java.util.List;

/** A survey CSV that was saved: how many trees and their tags. A file with any bad row saves nothing (422 IMPORT_FAILED). */
public record TreeImportResult(int imported, List<String> treeIds) {
}
