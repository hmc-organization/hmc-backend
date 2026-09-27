package ma.ensi.hmc.modules.infrastructure.repository;

import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.infrastructure.model.BedStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByRoom_Id(Long roomId);

    List<Bed> findByRoom_IdOrderByIdAsc(Long roomId);

    long countByRoom_IdAndStatus(Long roomId, BedStatus status);

    long countByStatus(BedStatus status);

    java.util.Optional<Bed> findFirstByRoom_IdAndStatusOrderByIdAsc(Long roomId, BedStatus status);

    Optional<Bed> findByIdAndStatus(Long id, BedStatus status);
}
