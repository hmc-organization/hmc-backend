package ma.ensi.hmc.modules.doctorworkspace.repository;

import ma.ensi.hmc.modules.doctorworkspace.model.Allergy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AllergyRepository extends JpaRepository<Allergy, Long> {
    Optional<Allergy> findByNameIgnoreCase(String name);
}
