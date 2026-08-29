package ma.ensi.hmc.modules.users.controller;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.auth.dto.ApiResponse;
import ma.ensi.hmc.core.dto.PaginatedResponse;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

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

        return ResponseEntity.ok(ApiResponse.<PaginatedResponse<UserDTO>>builder()
                .status(200)
                .title("Success")
                .message("Users fetched successfully")
                .data(paginatedData)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserDTO>> createUser(@RequestBody UserDTO requestDto) {
        UserDTO created = userService.createUser(requestDto, requestDto.getPassword());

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
    public ResponseEntity<ApiResponse<String>> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> request) {
        userService.resetPassword(id, request.get("newPassword"));
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .status(200)
                .title("Success")
                .message("Password updated successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }
}