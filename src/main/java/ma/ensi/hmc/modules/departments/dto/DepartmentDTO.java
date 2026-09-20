package ma.ensi.hmc.modules.departments.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentDTO {
    private Long id;

    @NotBlank(message = "Department name is required")
    @Size(max = 100, message = "Department name is too long")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ0-9\\s&'-]+$", message = "Department name contains invalid characters")
    private String name;

    @NotBlank(message = "Department code is required")
    @Pattern(regexp = "^[A-Za-z0-9]{1,10}$", message = "Department code must be 1-10 alphanumeric characters")
    private String code;

    @NotBlank(message = "Department description is required")
    @Size(max = 500, message = "Description is too long")
    @Pattern(regexp = "^[^<>]*$", message = "Description cannot contain HTML tags")
    private String description;

    private String status;

    private List<String> grades;
}