package org.appgens.booking.repository;

import java.util.List;
import org.appgens.booking.domain.Reservation;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Reservation entity.
 */
@SuppressWarnings("unused")
@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @Query("select reservation from Reservation reservation where reservation.owner.login = ?#{authentication.name}")
    List<Reservation> findByOwnerIsCurrentUser();

    @Query("select reservation from Reservation reservation where reservation.issuedBy.login = ?#{authentication.name}")
    List<Reservation> findByIssuedByIsCurrentUser();
}
