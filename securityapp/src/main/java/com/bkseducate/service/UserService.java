package com.bkseducate.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bkseducate.domain.model.Role;
import com.bkseducate.domain.model.User;
import com.bkseducate.domain.repository.UserRepository;
import com.bkseducate.service.Errors.BusinessException;
import com.bkseducate.service.Errors.NotFoundException;
import com.bkseducate.web.dto.Dtos.RegisterRequest;
import com.bkseducate.web.dto.Dtos.UserResponse;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    /** El registro público siempre crea un CLIENT; los administradores no se autoregistran. */
    @Transactional
    public UserResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new BusinessException("Ya existe un usuario con ese correo");
        }
        User saved = users.save(new User(req.name().trim(), email, encoder.encode(req.password()), Role.CLIENT));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse me(String email) {
        return users.findByEmail(email).map(UserService::toResponse)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }

    public static UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}
