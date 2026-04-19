package com.project.serviceb.repository;

import com.project.serviceb.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User,Long> {
        Optional<User> findByEmail(String email);
}
