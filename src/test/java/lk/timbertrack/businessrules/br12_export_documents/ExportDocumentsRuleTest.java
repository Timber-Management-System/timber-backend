package lk.timbertrack.businessrules.br12_export_documents;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br12_export_documents.ExportDocumentsRule.DocumentState;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExportDocumentsRuleTest {

    @Test
    void allRequiredVerifiedPasses() {
        List<DocumentState> docs = ExportDocumentsRule.REQUIRED.stream().map(t -> new DocumentState(t, "VERIFIED")).toList();
        assertThatCode(() -> ExportDocumentsRule.check(docs)).doesNotThrowAnyException();
    }

    @Test
    void missingOrUnverifiedFails() {
        List<DocumentState> docs = List.of(new DocumentState("EXPORT_PERMIT", "VERIFIED"), new DocumentState("PACKING_LIST", "DEFECTIVE"));
        assertThatThrownBy(() -> ExportDocumentsRule.check(docs)).isInstanceOf(BusinessRuleViolation.class)
                .hasMessageContaining("COMMERCIAL_INVOICE").hasMessageContaining("PACKING_LIST");
    }
}
