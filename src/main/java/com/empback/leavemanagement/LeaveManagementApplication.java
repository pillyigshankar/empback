package com.empback.leavemanagement;

import com.empback.leavemanagement.entity.AccountStatus;
import com.empback.leavemanagement.entity.Role;
import com.empback.leavemanagement.entity.User;
import com.empback.leavemanagement.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class LeaveManagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(LeaveManagementApplication.class, args);
    }

    @Bean
    CommandLineRunner seedAdmin(UserRepository users, PasswordEncoder passwordEncoder) {
        return args -> {
            if (!users.existsByEmployeeId("aatmia")) {
                User admin = new User();
                admin.setEmployeeId("aatmia");
                admin.setPassword(passwordEncoder.encode("aatmia@chennai"));
                admin.setFullName("Main Administrator");
                admin.setEmail("aatmia@localhost");
                admin.setDepartment("Administration");
                admin.setRole(Role.ROLE_ADMIN);
                admin.setAccountStatus(AccountStatus.ACTIVE);
                admin.setTotalLeavesQuota(24.0);
                admin.setLeavesRemaining(24.0);
                users.save(admin);
            }
        };
    }
}
