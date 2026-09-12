package ma.ensi.hmc.modules.infrastructure.repository;

import ma.ensi.hmc.modules.infrastructure.model.Bed;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BedRepository extends JpaRepository<Bed, Long> {
}
