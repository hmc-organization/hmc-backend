package ma.ensi.hmc.modules.users.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.core.dto.api.PaginatedResponse;
import ma.ensi.hmc.modules.users.dto.ChangePasswordRequest;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Users", description = "CRUD operations for users, doctors and patients")
public class UserController {

    private final UserService userService;

    @Operation(summary = "List users (paginated, searchable, filterable by role)")
    @GetMapping
    public ResponseEntity<SuccessResponse<PaginatedResponse<UserDTO>>> getUsers(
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

        return ResponseEntity.ok(SuccessResponse.<PaginatedResponse<UserDTO>>builder()
                .status(200)
                .title("Success")
                .message("Users fetched successfully")
                .data(paginatedData)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get user by ID")
    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse<UserDTO>> getUserById(@PathVariable Long id) {
        UserDTO userDTO = userService.getUserById(id);
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder()
                .status(200)
                .title("Success")
                .message("User fetched successfully")
                .data(userDTO)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Create a new user")
    @PostMapping
    public ResponseEntity<SuccessResponse<UserDTO>> createUser(@RequestBody UserDTO requestDto) {
        UserDTO created = userService.createUser(requestDto, requestDto.getPassword());

        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder()
                .status(201)
                .title("Created")
                .message("User created successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Update an existing user")
    @PutMapping("/{id}")
    public ResponseEntity<SuccessResponse<UserDTO>> updateUser(@PathVariable Long id, @RequestBody UserDTO dto) {
        UserDTO updated = userService.updateUser(id, dto);
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder()
                .status(200)
                .title("Updated")
                .message("User updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Delete a user")
    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(SuccessResponse.<Void>builder()
                .status(200)
                .title("Deleted")
                .message("User deleted successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Change own password")
    @PostMapping("/{id}/change-password")
    public ResponseEntity<SuccessResponse<String>> changePassword(@PathVariable Long id, @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return ResponseEntity.ok(SuccessResponse.<String>builder()
                .status(200)
                .title("Success")
                .message("Password updated successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Toggle 2FA for own account")
    @PatchMapping("/{id}/toggle-2fa")
    public ResponseEntity<SuccessResponse<Boolean>> toggle2FA(@PathVariable Long id) {
        boolean newState = userService.toggle2FA(id);
        return ResponseEntity.ok(SuccessResponse.<Boolean>builder()
                .status(200)
                .title("Success")
                .message("2FA status updated")
                .data(newState)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Upload Profile Image")
    @PostMapping("/{id}/upload-image")
    public ResponseEntity<SuccessResponse<String>> uploadProfileImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        try {
            String imageUrl = userService.uploadProfileImage(id, file);
            return ResponseEntity.ok(SuccessResponse.<String>builder()
                    .status(200)
                    .title("Success")
                    .message("Profile image uploaded successfully")
                    .data(imageUrl)
                    .timestamp(LocalDateTime.now())
                    .build());
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload image", e);
        }
    }

    @Operation(summary = "Remove Profile Image")
    @DeleteMapping("/{id}/remove-image")
    public ResponseEntity<SuccessResponse<Void>> removeProfileImage(@PathVariable Long id) {
        try {
            userService.removeProfileImage(id);
            return ResponseEntity.ok(SuccessResponse.<Void>builder()
                    .status(200)
                    .title("Success")
                    .message("Profile image removed from Cloudinary and DB successfully")
                    .timestamp(LocalDateTime.now())
                    .build());
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete image from Cloudinary", e);
        }
    }

    @Operation(summary = "Update own profile (Restricted fields)")
    @PutMapping("/{id}/profile")
    public ResponseEntity<SuccessResponse<UserDTO>> updateProfile(@PathVariable Long id, @RequestBody UserDTO dto) {
        UserDTO updated = userService.updateProfile(id, dto);
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder()
                .status(200)
                .title("Updated")
                .message("Profile updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }
}