package com.empback.leavemanagement.service;

import com.empback.leavemanagement.dto.LoginRequest;
import com.empback.leavemanagement.dto.LoginResponse;
import com.empback.leavemanagement.entity.AccountStatus;
import com.empback.leavemanagement.entity.User;
import com.empback.leavemanagement.exception.ApiException;
import com.empback.leavemanagement.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public LoginResponse login(LoginRequest request) {
        User user = users.findByEmployeeId(request.employeeId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid employee ID or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid employee ID or password");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            String message = user.getAccountStatus() == AccountStatus.ON_HOLD
                    ? "This account is on hold" : "This account has been deleted";
            throw new ApiException(HttpStatus.FORBIDDEN, message);
        }
        return new LoginResponse(tokenService.createToken(user), user.getEmployeeId(), user.getFullName(), user.getRole());
    }
}
