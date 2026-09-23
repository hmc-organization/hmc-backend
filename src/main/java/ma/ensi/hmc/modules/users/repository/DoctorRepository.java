package ma.ensi.hmc.modules.users.repository;

import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.DoctorGrade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    boolean existsByLicenseNumber(String licenseNumber);

    List<Doctor> findByDepartment_Id(Long departmentId);

    List<Doctor> findByDepartment_IdAndGradeIn(Long departmentId, List<DoctorGrade> grades);

    boolean existsByDepartment_IdAndGrade(Long departmentId, DoctorGrade grade);
}