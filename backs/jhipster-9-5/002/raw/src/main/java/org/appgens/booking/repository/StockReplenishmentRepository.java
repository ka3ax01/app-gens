package org.appgens.booking.repository;

import java.util.List;
import org.appgens.booking.domain.StockReplenishment;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the StockReplenishment entity.
 */
@SuppressWarnings("unused")
@Repository
public interface StockReplenishmentRepository extends JpaRepository<StockReplenishment, Long> {
    @Query(
        "select stockReplenishment from StockReplenishment stockReplenishment where stockReplenishment.createdBy.login = ?#{authentication.name}"
    )
    List<StockReplenishment> findByCreatedByIsCurrentUser();
}
