package lk.timbertrack.sales.fr39_invoicing_payments.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.Payment;

/** Data access for sales.payments. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PaymentRepository extends BaseRepository<Payment> {

}
