package ma.ensi.hmc.modules.departments.repository;

import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.model.DepartmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {
    boolean existsByName(String name);

    Optional<Department> findByNameIgnoreCase(String name);

    long countByStatus(DepartmentStatus status);

    java.util.List<Department> findByStatusOrderByNameAsc(DepartmentStatus status);

    @Query("SELECT d FROM Department d WHERE " +
            "(:status IS NULL OR d.status = :status) AND " +
            "(:search IS NULL OR :search = '' OR " +
            "LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(d.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Department> searchDepartments(@Param("search") String search,
                                        @Param("status") DepartmentStatus status,
                                        Pageable pageable);
}
