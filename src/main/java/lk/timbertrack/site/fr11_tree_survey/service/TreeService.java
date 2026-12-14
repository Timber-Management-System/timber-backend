package lk.timbertrack.site.fr11_tree_survey.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeRequest;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeResponse;
import lk.timbertrack.site.fr11_tree_survey.domain.Tree;
import lk.timbertrack.site.fr11_tree_survey.repository.TreeRepository;
import org.springframework.stereotype.Service;

/**
 * FR-11 Tree survey: business logic for site.trees.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class TreeService extends CrudService<Tree, TreeRequest, TreeResponse> {

    private static final Set<String> FILTERS = Set.of("tagNo", "lotId", "speciesId", "condition", "isProtected", "status", "surveyedOn", "surveyedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "tagNo", "lotId", "speciesId", "girthCm", "heightM", "estVolumeM3", "latitude", "longitude", "condition", "isProtected", "status", "surveyedOn", "surveyedBy");
    private static final Set<String> SEARCH = Set.of("tagNo");

    public TreeService(TreeRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "site.trees";
    }

    @Override
    protected Tree newEntity() {
        return new Tree();
    }

    @Override
    protected void apply(TreeRequest request, Tree entity) {
        TreeMapper.apply(request, entity);
    }

    @Override
    protected TreeResponse toResponse(Tree entity) {
        return TreeMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(TreeRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(Tree e, TreeRequest r) {
        // TODO(FR-11): On create: BR-02 set is_protected from site.protected_species for the species; BR-13 compute est_volume_m3 with VolumeCalculator if girth and height are given.
    }

    @Override
    protected void beforeUpdate(Tree e, TreeRequest r) {
        // TODO(FR-11): block changes that the current status does not allow (for example after approval).
    }


}
