package com.apipulse.user;

import com.apipulse.common.exception.ResourceNotFoundException;
import com.apipulse.user.dto.UpdateRoleRequest;
import com.apipulse.user.dto.UpdateUserRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public Page<User> findAll(Role roleFilter, Pageable pageable) {
        if (roleFilter != null) {
            return userRepository.findByRole(roleFilter, pageable);
        }
        return userRepository.findAll(pageable);
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    @Transactional
    public User updateName(Long id, UpdateUserRequest request) {
        User user = findById(id);
        user.setName(request.name());
        return userRepository.save(user);
    }

    @Transactional
    public User updateRole(Long id, UpdateRoleRequest request) {
        User user = findById(id);
        user.setRole(request.role());
        return userRepository.save(user);
    }

    @Transactional
    public void delete(Long id) {
        if (!userRepository.existsById(id)) {
            throw ResourceNotFoundException.of("User", id);
        }
        userRepository.deleteById(id);
    }
}
