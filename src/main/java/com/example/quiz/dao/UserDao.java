package com.example.quiz.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.quiz.entity.User;

@Repository
public interface UserDao extends JpaRepository<User, Long> {
    
    // 透過 Email 尋找使用者 (填答主表與此欄位外鍵連動)
    Optional<User> findByEmail(String email);
    
    // ➕ 確保有這行方法，用來檢查 Email 是否重複
    boolean existsByEmail(String email);
    
    // 註冊或填答時，檢查電話是否重複
    boolean existsByPhone(String phone);
    
}