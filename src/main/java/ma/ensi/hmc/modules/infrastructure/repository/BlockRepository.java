package ma.ensi.hmc.modules.infrastructure.repository;

import ma.ensi.hmc.modules.infrastructure.model.Block;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BlockRepository extends JpaRepository<Block, Long> {
    boolean existsByDepartment_Id(Long departmentId);
}
