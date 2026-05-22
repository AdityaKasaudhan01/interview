package com.ai.interview.controller;

import com.ai.interview.model.User;
import com.ai.interview.service.AuthService;
import com.ai.interview.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody Map<String, String> req) {
        String result = authService.register(req.get("username"), req.get("password"));
        if (result.equals("User already exists")) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody Map<String, String> req) {
        User user = authService.authenticate(req.get("username"), req.get("password"));
        if (user == null) {
            return ResponseEntity.status(401).body("Invalid credentials");
        }
        return ResponseEntity.ok(jwtUtil.generateToken(user.getUsername(), user.getRole()));
    }
}
