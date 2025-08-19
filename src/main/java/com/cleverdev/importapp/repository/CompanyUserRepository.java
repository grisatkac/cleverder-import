package com.cleverdev.importapp.repository;

import com.cleverdev.importapp.entity.CompanyUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompanyUserRepository extends JpaRepository<CompanyUser, Long> {
    
    /**
     * Find a user by their login
     * @param login the user login
     * @return Optional containing the user if found
     */
    Optional<CompanyUser> findByLogin(String login);
    
    /**
     * Check if a user exists by login
     * @param login the user login
     * @return true if user exists, false otherwise
     */
    boolean existsByLogin(String login);
}

