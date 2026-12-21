package org.appgens.booking.repository;

import java.util.List;
import org.appgens.booking.domain.ProductReturn;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the ProductReturn entity.
 */
@SuppressWarnings("unused")
@Repository
public interface ProductReturnRepository extends JpaRepository<ProductReturn, Long> {
    @Query("select productReturn from ProductReturn productReturn where productReturn.createdBy.login = ?#{authentication.name}")
    List<ProductReturn> findByCreatedByIsCurrentUser();
}
