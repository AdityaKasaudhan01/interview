package com.ai.interview.service;

import com.ai.interview.model.User;
import com.ai.interview.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private UserRepository repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public String register(String username, String password) {
        if (repo.findByUsername(username).isPresent()) {
            return "User already exists";
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("ROLE_USER");
        repo.save(user);
        return "Registered successfully";
    }

    public User authenticate(String username, String password) {
        return repo.findByUsername(username)
                .filter(u -> passwordEncoder.matches(password, u.getPassword()))
                .orElse(null);
    }
}