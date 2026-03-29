package com.echozoo.aiservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.echozoo.aiservice.entity.User;
import java.util.Optional;

/**
 * 用户数据访问接口
 */
public interface UserRepository extends JpaRepository<User, Long> {
    
    Optional<User> findByUsername(String username);
    
    Optional<User> findByEmail(String email);
}
