package lk.timbertrack.sales.fr35_customers.service;

import lk.timbertrack.sales.fr35_customers.api.dto.CustomerRequest;
import lk.timbertrack.sales.fr35_customers.api.dto.CustomerResponse;
import lk.timbertrack.sales.fr35_customers.domain.Customer;

/** Plain Java mapping between Customer and its DTOs. Add a field here when you add a column. */
public final class CustomerMapper {

    private CustomerMapper() {
    }

    public static CustomerResponse toResponse(Customer e) {
        return new CustomerResponse(
                e.getId(),
                e.getCustomerCode(),
                e.getName(),
                e.getType(),
                e.getCreditLimit(),
                e.getPaymentTermsDays(),
                e.getOnHold(),
                e.getHoldReason(),
                e.getContactName(),
                e.getEmail(),
                e.getPhone(),
                e.getAddress(),
                e.getPortalAccess(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CustomerRequest r, Customer e) {
        if (r.customerCode() != null) {
            e.setCustomerCode(r.customerCode());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.creditLimit() != null) {
            e.setCreditLimit(r.creditLimit());
        }
        if (r.paymentTermsDays() != null) {
            e.setPaymentTermsDays(r.paymentTermsDays());
        }
        if (r.onHold() != null) {
            e.setOnHold(r.onHold());
        }
        if (r.holdReason() != null) {
            e.setHoldReason(r.holdReason());
        }
        if (r.contactName() != null) {
            e.setContactName(r.contactName());
        }
        if (r.email() != null) {
            e.setEmail(r.email());
        }
        if (r.phone() != null) {
            e.setPhone(r.phone());
        }
        if (r.address() != null) {
            e.setAddress(r.address());
        }
        if (r.portalAccess() != null) {
            e.setPortalAccess(r.portalAccess());
        }
    }
}
