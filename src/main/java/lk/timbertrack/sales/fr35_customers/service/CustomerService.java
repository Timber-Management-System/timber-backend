package lk.timbertrack.sales.fr35_customers.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.sales.fr35_customers.api.dto.CustomerRequest;
import lk.timbertrack.sales.fr35_customers.api.dto.CustomerResponse;
import lk.timbertrack.sales.fr35_customers.domain.Customer;
import lk.timbertrack.sales.fr35_customers.repository.CustomerRepository;
import org.springframework.stereotype.Service;

/**
 * FR-35 Customers: business logic for sales.customers.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CustomerService extends CrudService<Customer, CustomerRequest, CustomerResponse> {

    private static final Set<String> FILTERS = Set.of("customerCode", "name", "type", "paymentTermsDays", "onHold", "holdReason", "contactName", "email", "phone", "address", "portalAccess");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "customerCode", "name", "type", "creditLimit", "paymentTermsDays", "onHold", "holdReason", "contactName", "email", "phone", "address", "portalAccess");
    private static final Set<String> SEARCH = Set.of("customerCode", "name", "email", "phone");

    public CustomerService(CustomerRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sales.customers";
    }

    @Override
    protected Customer newEntity() {
        return new Customer();
    }

    @Override
    protected void apply(CustomerRequest request, Customer entity) {
        CustomerMapper.apply(request, entity);
    }

    @Override
    protected CustomerResponse toResponse(Customer entity) {
        return CustomerMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CustomerRequest request) {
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
    protected void beforeCreate(Customer e, CustomerRequest r) {
        // TODO(FR-35): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Customer e, CustomerRequest r) {
        // TODO(FR-35): block changes that the current status does not allow (for example after approval).
    }


}
