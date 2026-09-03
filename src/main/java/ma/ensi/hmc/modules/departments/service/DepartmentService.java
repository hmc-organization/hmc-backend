package ma.ensi.hmc.modules.departments.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.departments.dto.DepartmentDTO;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.model.DepartmentStatus;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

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

    @Transactional
    public DepartmentDTO createDepartment(DepartmentDTO dto) {
        if (departmentRepository.existsByName(dto.getName())) {
            throw new RuntimeException("Department name already exists!");
        }

        Department department = new Department();
        department.setName(dto.getName());
        department.setDescription(dto.getDescription());
        department.setStatus(dto.getStatus() != null
                ? DepartmentStatus.valueOf(dto.getStatus().toUpperCase())
                : DepartmentStatus.ACTIVE);

        return mapToDTO(departmentRepository.save(department));
    }

    @Transactional
    public DepartmentDTO updateDepartment(Long id, DepartmentDTO dto) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        if (dto.getName() != null) {
            department.setName(dto.getName());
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
        return DepartmentDTO.builder()
                .id(department.getId())
                .name(department.getName())
                .description(department.getDescription())
                .status(department.getStatus() != null ? department.getStatus().toString() : null)
                .build();
    }
}
