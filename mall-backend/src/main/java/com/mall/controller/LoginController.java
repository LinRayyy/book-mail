package com.mall.controller;

import com.mall.dto.LoginRequest;
import com.mall.dto.LoginResponse;
import com.mall.entity.User;
import com.mall.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class LoginController {

    private final UserRepository userRepository;

    public LoginController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        var userOpt = userRepository.findByUsername(request.getUsername());
        if (userOpt.isPresent() && userOpt.get().getPassword().equals(request.getPassword())) {
            User u = userOpt.get();
            LoginResponse resp = new LoginResponse(u.getId(), u.getUsername(), u.getRole());
            return ResponseEntity.ok(resp);
        }
        return ResponseEntity.status(401).body(Map.of("error", "用户名或密码错误"));
    }
}
