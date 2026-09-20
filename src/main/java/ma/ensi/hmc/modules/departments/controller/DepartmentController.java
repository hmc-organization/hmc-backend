package ma.ensi.hmc.modules.departments.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.PaginatedResponse;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.departments.dto.DepartmentDTO;
import ma.ensi.hmc.modules.departments.dto.DepartmentStatsDTO;
import ma.ensi.hmc.modules.departments.service.DepartmentService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/departments")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Departments", description = "CRUD operations for hospital departments (IT_MANAGER, DIRECTOR only)")
@PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR')")
public class DepartmentController {

    private final DepartmentService departmentService;

    @Operation(summary = "List departments (paginated, searchable, optionally filtered by status)")
    @GetMapping
    public ResponseEntity<SuccessResponse<PaginatedResponse<DepartmentDTO>>> getDepartments(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<DepartmentDTO> departmentsPage = departmentService.getAllDepartments(search, status, page, size);

        PaginatedResponse<DepartmentDTO> paginatedData = PaginatedResponse.<DepartmentDTO>builder()
                .items(departmentsPage.getContent())
                .currentPage(departmentsPage.getNumber())
                .pageSize(departmentsPage.getSize())
                .totalElements(departmentsPage.getTotalElements())
                .totalPages(departmentsPage.getTotalPages())
                .build();

        return ResponseEntity.ok(SuccessResponse.<PaginatedResponse<DepartmentDTO>>builder()
                .status(200)
                .title("Success")
                .message("Departments fetched successfully")
                .data(paginatedData)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get department statistics (total, fully active, incomplete/locked, managed rooms)")
    @GetMapping("/stats")
    public ResponseEntity<SuccessResponse<DepartmentStatsDTO>> getStats() {
        DepartmentStatsDTO stats = departmentService.getStats();
        return ResponseEntity.ok(SuccessResponse.<DepartmentStatsDTO>builder()
                .status(200)
                .title("Success")
                .message("Department statistics fetched successfully")
                .data(stats)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get a department by id")
    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse<DepartmentDTO>> getDepartmentById(@PathVariable Long id) {
        DepartmentDTO department = departmentService.getDepartmentById(id);
        return ResponseEntity.ok(SuccessResponse.<DepartmentDTO>builder()
                .status(200)
                .title("Success")
                .message("Department fetched successfully")
                .data(department)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List doctor grades not yet assigned in a department (looked up by name)")
    @GetMapping("/{name}/available-grades")
    public ResponseEntity<SuccessResponse<List<String>>> getAvailableGrades(@PathVariable String name) {
        List<String> grades = departmentService.getAvailableGrades(name);
        return ResponseEntity.ok(SuccessResponse.<List<String>>builder()
                .status(200)
                .title("Success")
                .message("Available grades fetched successfully")
                .data(grades)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Create a new department")
    @PostMapping
    public ResponseEntity<SuccessResponse<DepartmentDTO>> createDepartment(@Valid @RequestBody DepartmentDTO dto) {
        DepartmentDTO created = departmentService.createDepartment(dto);

        return ResponseEntity.ok(SuccessResponse.<DepartmentDTO>builder()
                .status(201)
                .title("Created")
                .message("Department created successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Update an existing department")
    @PutMapping("/{id}")
    public ResponseEntity<SuccessResponse<DepartmentDTO>> updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentDTO dto) {
        DepartmentDTO updated = departmentService.updateDepartment(id, dto);
        return ResponseEntity.ok(SuccessResponse.<DepartmentDTO>builder()
                .status(200)
                .title("Updated")
                .message("Department updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Delete a department")
    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessResponse<Void>> deleteDepartment(@PathVariable Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.ok(SuccessResponse.<Void>builder()
                .status(200)
                .title("Deleted")
                .message("Department deleted successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }
}
