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

    // @PreAuthorize("hasAuthority('IT_MANAGER')")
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
}