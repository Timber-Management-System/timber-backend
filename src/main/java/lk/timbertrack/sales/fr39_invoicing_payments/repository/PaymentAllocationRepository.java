package lk.timbertrack.sales.fr39_invoicing_payments.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.PaymentAllocation;

/** Data access for sales.payment_allocations. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PaymentAllocationRepository extends BaseRepository<PaymentAllocation> {
    /** Rows of one parent, oldest first. */
    List<PaymentAllocation> findByPaymentIdOrderByIdAsc(Long paymentId);
}
