package lk.timbertrack.sales.fr35_customers.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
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
    private static final Set<String> ALLOWED_PORTAL_ACCESS = Set.of("NONE", "INVITED", "ACTIVE", "SUSPENDED");

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository repository, AuditService audit) {
        super(repository, audit);
        this.customerRepository = repository;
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
        String normalizedCode = e.getCustomerCode() == null
                ? ""
                : e.getCustomerCode().trim().toUpperCase(Locale.ROOT);
        if (normalizedCode.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Customer code is required");
        }
        e.setCustomerCode(normalizedCode);

        if (customerRepository.existsByCustomerCodeIgnoreCase(normalizedCode)) {
            throw new ApiException(
                    PlatformErrorCode.DATA_CONFLICT,
                    "Customer code '" + normalizedCode + "' already exists");
        }

        if (e.getCreditLimit() == null) {
            e.setCreditLimit(BigDecimal.ZERO);
        }
        if (e.getPaymentTermsDays() == null) {
            e.setPaymentTermsDays(0);
        }
        if (e.getOnHold() == null) {
            e.setOnHold(Boolean.FALSE);
        }
        if (e.getPortalAccess() == null || e.getPortalAccess().trim().isEmpty()) {
            e.setPortalAccess("NONE");
        }

        validateCustomerState(e);
    }

    @Override
    protected void beforeUpdate(Customer e, CustomerRequest r) {
        if (r.customerCode() != null && !r.customerCode().trim().equalsIgnoreCase(e.getCustomerCode())) {
            throw new ApiException(
                    PlatformErrorCode.DATA_CONFLICT,
                    "Customer code cannot be changed after creation");
        }

        validateCustomerState(e);
    }

    private void validateCustomerState(Customer e) {
        if (e.getName() == null || e.getName().trim().isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Customer name is required");
        }
        e.setName(e.getName().trim());

        BigDecimal limit = e.getCreditLimit() == null ? BigDecimal.ZERO : e.getCreditLimit();
        int termsDays = e.getPaymentTermsDays() == null ? 0 : e.getPaymentTermsDays();

        if (termsDays == 0 && limit.compareTo(BigDecimal.ZERO) > 0) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Cash customers (0 payment terms days) must have a 0.00 credit limit");
        }

        if (Boolean.TRUE.equals(e.getOnHold())
                && (e.getHoldReason() == null || e.getHoldReason().trim().isEmpty())) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "A reason is required when placing a customer on hold");
        }

        if (e.getPortalAccess() != null) {
            String normalizedPortal = e.getPortalAccess().trim().toUpperCase(Locale.ROOT);
            if (!ALLOWED_PORTAL_ACCESS.contains(normalizedPortal)) {
                throw new ApiException(
                        PlatformErrorCode.VALIDATION_FAILED,
                        "Invalid portal access value: " + e.getPortalAccess());
            }
            e.setPortalAccess(normalizedPortal);
        }
    }
}
