package lk.timbertrack.sales.fr35_customers.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr35_customers.domain.Customer;

/** Data access for sales.customers. Paging, sorting and filters come from {@link BaseRepository}. */
public interface CustomerRepository extends BaseRepository<Customer> {

    boolean existsByCustomerCodeIgnoreCase(String customerCode);
}
