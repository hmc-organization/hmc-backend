package ma.ensi.hmc.modules.users.controller;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.ApiResponse;
import ma.ensi.hmc.core.dto.PaginatedResponse;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<PaginatedResponse<UserDTO>>> getUsers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<UserDTO> usersPage = userService.getAllUsers(search, role, page, size);

        PaginatedResponse<UserDTO> paginatedData = PaginatedResponse.<UserDTO>builder()
                .items(usersPage.getContent())
                .currentPage(usersPage.getNumber())
                .pageSize(usersPage.getSize())
                .totalElements(usersPage.getTotalElements())
                .totalPages(usersPage.getTotalPages())
                .build();

        ApiResponse<PaginatedResponse<UserDTO>> response = ApiResponse.<PaginatedResponse<UserDTO>>builder()
                .status(200)
                .title("Success")
                .message("Users fetched successfully")
                .data(paginatedData)
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserDTO>> createUser(@RequestBody java.util.Map<String, String> request) {
        UserDTO dto = UserDTO.builder()
                .firstName(request.get("firstName"))
                .lastName(request.get("lastName"))
                .email(request.get("email"))
                .phone(request.get("phone"))
                .role(request.get("role"))
                .specialty(request.get("specialty"))
                .status(request.get("status"))
                .build();

        UserDTO created = userService.createUser(dto, request.get("password"));

        return ResponseEntity.ok(ApiResponse.<UserDTO>builder()
                .status(201)
                .title("Created")
                .message("User created successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDTO>> updateUser(@PathVariable Long id, @RequestBody UserDTO dto) {
        UserDTO updated = userService.updateUser(id, dto);
        return ResponseEntity.ok(ApiResponse.<UserDTO>builder()
                .status(200)
                .title("Updated")
                .message("User updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(200)
                .title("Deleted")
                .message("User deleted successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<ApiResponse<String>> resetPassword(@PathVariable Long id, @RequestBody java.util.Map<String, String> request) {
        userService.resetPassword(id, request.get("newPassword"));
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .status(200)
                .title("Success")
                .message("Password updated successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }
}