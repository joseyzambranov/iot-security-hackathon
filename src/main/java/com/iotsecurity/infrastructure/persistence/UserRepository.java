package com.iotsecurity.infrastructure.persistence;

import com.iotsecurity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    List<User> findByRole(User.UserRole role);

    List<User> findByIsEnabled(Boolean isEnabled);

    @Query("SELECT u FROM User u WHERE u.lastLogin < :threshold")
    List<User> findUsersNotLoggedInSince(@Param("threshold") LocalDateTime threshold);

    @Query("SELECT u FROM User u WHERE u.failedLoginAttempts >= :threshold")
    List<User> findUsersWithFailedLoginAttempts(@Param("threshold") Integer threshold);

    @Query("SELECT u FROM User u WHERE u.isAccountNonLocked = false")
    List<User> findLockedUsers();

    @Query("SELECT u FROM User u WHERE u.role IN :roles")
    List<User> findByRoles(@Param("roles") List<User.UserRole> roles);

    @Query("SELECT COUNT(u) FROM User u WHERE u.role = :role")
    long countByRole(@Param("role") User.UserRole role);

    @Query("SELECT COUNT(u) FROM User u WHERE u.isEnabled = true")
    long countActiveUsers();

    @Query("SELECT u FROM User u WHERE u.createdAt BETWEEN :startDate AND :endDate")
    List<User> findUsersCreatedBetween(@Param("startDate") LocalDateTime startDate,
                                      @Param("endDate") LocalDateTime endDate);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}