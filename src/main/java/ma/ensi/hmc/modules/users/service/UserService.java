package ma.ensi.hmc.modules.users.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public Page<UserDTO> getAllUsers(String search, String role, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<User> users;

        if (search != null && !search.trim().isEmpty()) {
            users = userRepository.searchUsers(search, pageable);
        } else if (role != null && !role.equals("ALL")) {
            try {
                Role enumRole = Role.valueOf(role.toUpperCase());
                users = userRepository.findByRole(enumRole, pageable);
            } catch (IllegalArgumentException e) {
                users = userRepository.findAll(pageable);
            }
        } else {
            users = userRepository.findAll(pageable);
        }

        return users.map(this::mapToDTO);
    }

    private UserDTO mapToDTO(User user) {
        String specialty = "—";

        if (user instanceof Doctor doctor) {
            specialty = doctor.getSpecialty();
        }

        return UserDTO.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().toString())
                .status(user.getStatus().toString())
                .specialty(specialty)
                .lastAccess("Just now")
                .build();
    }
}