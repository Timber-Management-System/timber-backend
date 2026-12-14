package lk.timbertrack.businessrules.br12_export_documents;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** BR-12 export documents: an export can only be marked ready / shipped when every required document is VERIFIED. */
public final class ExportDocumentsRule {

    public static final List<String> REQUIRED = List.of("EXPORT_PERMIT", "COMMERCIAL_INVOICE", "PACKING_LIST", "PHYTOSANITARY");

    private ExportDocumentsRule() {
    }

    public record DocumentState(String docType, String verification) {
    }

    public static void check(Collection<DocumentState> documents) {
        List<String> missing = new ArrayList<>();
        for (String type : REQUIRED) {
            boolean ok = documents.stream().anyMatch(d -> type.equals(d.docType()) && "VERIFIED".equals(d.verification()));
            if (!ok) {
                missing.add(type);
            }
        }
        if (!missing.isEmpty()) {
            throw new BusinessRuleViolation(BusinessRuleCode.EXPORT_DOCS_INCOMPLETE, "not verified yet: " + String.join(", ", missing));
        }
    }
}
