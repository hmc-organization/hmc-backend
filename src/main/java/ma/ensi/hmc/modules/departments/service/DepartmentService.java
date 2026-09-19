package ma.ensi.hmc.modules.departments.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.departments.dto.DepartmentDTO;
import ma.ensi.hmc.modules.departments.dto.DepartmentStatsDTO;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.model.DepartmentStatus;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import ma.ensi.hmc.modules.infrastructure.repository.ConsultationRoomRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.DoctorGrade;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final ConsultationRoomRepository consultationRoomRepository;

    public Page<DepartmentDTO> getAllDepartments(String search, String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        DepartmentStatus statusFilter = null;
        if (status != null && !status.trim().isEmpty()) {
            statusFilter = DepartmentStatus.valueOf(status.trim().toUpperCase());
        }

        Page<Department> departments = departmentRepository.searchDepartments(search, statusFilter, pageable);

        return departments.map(this::mapToDTO);
    }

    public DepartmentDTO getDepartmentById(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));
        return mapToDTO(department);
    }

    public DepartmentStatsDTO getStats() {
        return DepartmentStatsDTO.builder()
                .totalDepartments(departmentRepository.count())
                .fullyActive(departmentRepository.countByStatus(DepartmentStatus.ACTIVE))
                .incompleteOrLocked(departmentRepository.countByStatus(DepartmentStatus.INACTIVE))
                .managedRooms(consultationRoomRepository.count())
                .build();
    }

    public List<String> getAvailableGrades(String departmentName) {
        Department department = departmentRepository.findByNameIgnoreCase(departmentName)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        Set<DoctorGrade> takenGrades = doctorRepository.findByDepartment_Id(department.getId()).stream()
                .map(Doctor::getGrade)
                .collect(Collectors.toSet());

        return Arrays.stream(DoctorGrade.values())
                .filter(grade -> !takenGrades.contains(grade))
                .map(DoctorGrade::getLabel)
                .collect(Collectors.toList());
    }

    @Transactional
    public DepartmentDTO createDepartment(DepartmentDTO dto) {
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new RuntimeException("Department name is required");
        }
        if (dto.getDescription() == null || dto.getDescription().trim().isEmpty()) {
            throw new RuntimeException("Department description is required");
        }
        if (departmentRepository.existsByName(dto.getName())) {
            throw new RuntimeException("Department name already exists!");
        }

        String code = dto.getCode() != null ? dto.getCode().trim().toUpperCase() : null;
        if (code == null || code.isEmpty()) {
            throw new RuntimeException("Department code is required");
        }
        if (departmentRepository.existsByCode(code)) {
            throw new RuntimeException("Department code already exists!");
        }

        Department department = new Department();
        department.setName(dto.getName());
        department.setCode(code);
        department.setDescription(dto.getDescription());
        department.setStatus(DepartmentStatus.INACTIVE);

        return mapToDTO(departmentRepository.save(department));
    }

    @Transactional
    public DepartmentDTO updateDepartment(Long id, DepartmentDTO dto) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        String oldName = department.getName();
        if (dto.getName() != null && !dto.getName().equals(oldName)) {
            if (departmentRepository.existsByName(dto.getName())) {
                throw new RuntimeException("Department name already exists!");
            }
            department.setName(dto.getName());

            // Sync department name across doctors specialty so datatable updates instantly
            List<Doctor> doctors = doctorRepository.findByDepartment_Id(department.getId());
            for (Doctor doc : doctors) {
                doc.setSpecialty(dto.getName());
                doctorRepository.save(doc);
            }
        }
        if (dto.getCode() != null) {
            String newCode = dto.getCode().trim().toUpperCase();
            if (!newCode.equals(department.getCode())) {
                if (departmentRepository.existsByCode(newCode)) {
                    throw new RuntimeException("Department code already exists!");
                }
                department.setCode(newCode);
            }
        }
        if (dto.getDescription() != null) {
            department.setDescription(dto.getDescription());
        }
        if (dto.getStatus() != null) {
            department.setStatus(DepartmentStatus.valueOf(dto.getStatus().toUpperCase()));
        }

        return mapToDTO(departmentRepository.save(department));
    }

    @Transactional
    public void deleteDepartment(Long id) {
        if (!departmentRepository.existsById(id)) {
            throw new RuntimeException("Department not found");
        }
        departmentRepository.deleteById(id);
    }

    private DepartmentDTO mapToDTO(Department department) {
        List<String> grades = doctorRepository.findByDepartment_Id(department.getId()).stream()
                .map(Doctor::getGrade)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .map(DoctorGrade::getLabel)
                .collect(Collectors.toList());

        return DepartmentDTO.builder()
                .id(department.getId())
                .name(department.getName())
                .code(department.getCode())
                .description(department.getDescription())
                .status(department.getStatus() != null ? department.getStatus().toString() : null)
                .grades(grades)
                .build();
    }
}