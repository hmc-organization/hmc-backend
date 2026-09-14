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
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Users", description = "CRUD operations for users, doctors and patients")
public class UserController {

    private final UserService userService;

    @Operation(summary = "List users")
    @GetMapping
    public ResponseEntity<SuccessResponse<PaginatedResponse<UserDTO>>> getUsers(@RequestParam(defaultValue = "") String search, @RequestParam(defaultValue = "ALL") String role, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        Page<UserDTO> usersPage = userService.getAllUsers(search, role, page, size);
        PaginatedResponse<UserDTO> paginatedData = PaginatedResponse.<UserDTO>builder().items(usersPage.getContent()).currentPage(usersPage.getNumber()).pageSize(usersPage.getSize()).totalElements(usersPage.getTotalElements()).totalPages(usersPage.getTotalPages()).build();
        return ResponseEntity.ok(SuccessResponse.<PaginatedResponse<UserDTO>>builder().status(200).title("Success").message("Users fetched successfully").data(paginatedData).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Get user by ID")
    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse<UserDTO>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder().status(200).title("Success").message("User fetched successfully").data(userService.getUserById(id)).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Create a new user")
    @PostMapping
    public ResponseEntity<SuccessResponse<UserDTO>> createUser(@RequestBody UserDTO requestDto) {
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder().status(201).title("Created").message("User created successfully").data(userService.createUser(requestDto, requestDto.getPassword())).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Update an existing user")
    @PutMapping("/{id}")
    public ResponseEntity<SuccessResponse<UserDTO>> updateUser(@PathVariable Long id, @RequestBody UserDTO dto) {
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder().status(200).title("Updated").message("User updated successfully").data(userService.updateUser(id, dto)).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Delete a user")
    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(SuccessResponse.<Void>builder().status(200).title("Deleted").message("User deleted successfully").timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Change own password")
    @PostMapping("/{id}/change-password")
    public ResponseEntity<SuccessResponse<String>> changePassword(@PathVariable Long id, @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return ResponseEntity.ok(SuccessResponse.<String>builder().status(200).title("Success").message("Password updated successfully").timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Toggle 2FA for own account")
    @PutMapping("/{id}/toggle-2fa")
    public ResponseEntity<SuccessResponse<Map<String, Object>>> toggle2FA(@PathVariable Long id) {
        Map<String, Object> result = userService.toggle2FA(id);
        return ResponseEntity.ok(SuccessResponse.<Map<String, Object>>builder().status(200).title("Success").message("2FA status updated").data(result).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Upload Profile Image")
    @PostMapping("/{id}/upload-image")
    public ResponseEntity<SuccessResponse<String>> uploadProfileImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(SuccessResponse.<String>builder().status(200).title("Success").message("Profile image uploaded successfully").data(userService.uploadProfileImage(id, file)).timestamp(LocalDateTime.now()).build());
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload image", e);
        }
    }

    @Operation(summary = "Remove Profile Image")
    @DeleteMapping("/{id}/remove-image")
    public ResponseEntity<SuccessResponse<Void>> removeProfileImage(@PathVariable Long id) {
        try {
            userService.removeProfileImage(id);
            return ResponseEntity.ok(SuccessResponse.<Void>builder().status(200).title("Success").message("Profile image removed from Cloudinary and DB successfully").timestamp(LocalDateTime.now()).build());
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete image from Cloudinary", e);
        }
    }

    @Operation(summary = "Update own profile (Restricted fields)")
    @PutMapping("/{id}/profile")
    public ResponseEntity<SuccessResponse<UserDTO>> updateProfile(@PathVariable Long id, @RequestBody UserDTO dto) {
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder().status(200).title("Updated").message("Profile updated successfully").data(userService.updateProfile(id, dto)).timestamp(LocalDateTime.now()).build());
    }
}