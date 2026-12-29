package lk.timbertrack.sales.fr35_customers.repository;

import java.util.List;
import java.util.Optional;
import lk.timbertrack.sales.fr35_customers.domain.CustomerDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerDocumentRepository extends JpaRepository<CustomerDocument, Long> {

    List<CustomerDocument> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<CustomerDocument> findByIdAndCustomerId(Long id, Long customerId);

    @Modifying
    @Query("DELETE FROM CustomerDocument d WHERE d.id = :id AND d.customer.id = :customerId")
    int deleteByIdAndCustomerId(@Param("id") Long id, @Param("customerId") Long customerId);
}
