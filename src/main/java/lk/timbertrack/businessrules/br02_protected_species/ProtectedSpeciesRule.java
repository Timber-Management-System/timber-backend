package lk.timbertrack.businessrules.br02_protected_species;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;

/** BR-02 protected species: a protected tree can only be approved or felled with an approval reference. */
public final class ProtectedSpeciesRule {

    private ProtectedSpeciesRule() {
    }

    public static void check(boolean protectedSpecies, String approvalRef) {
        if (protectedSpecies && (approvalRef == null || approvalRef.isBlank())) {
            throw new BusinessRuleViolation(BusinessRuleCode.PROTECTED_SPECIES_BLOCKED,
                    "this species is protected; an approval reference is required");
        }
    }
}
