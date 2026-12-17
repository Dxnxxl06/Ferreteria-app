package com.bkseducate.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.bkseducate.domain.model.Role;
import com.bkseducate.domain.model.User;
import com.bkseducate.domain.repository.UserRepository;

/**
 * Crea el primer administrador si no existe ninguno. El correo y la contraseña vienen de
 * {@code app.admin.email} / {@code app.admin.password}; si faltan, no se crea nada.
 */
@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminInitializer(UserRepository users, PasswordEncoder encoder,
            @Value("${app.admin.email:}") String email, @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("No hay administrador y no se configuró ADMIN_EMAIL / ADMIN_PASSWORD; no se creó ninguno");
            return;
        }
        users.save(new User("Administrador", email.trim().toLowerCase(), encoder.encode(password), Role.ADMIN));
        log.info("Administrador inicial creado: {}", email);
    }
}
