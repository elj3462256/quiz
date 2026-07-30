package com.example.quiz.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.quiz.entity.QuizResponse;

@Repository
public interface QuizResponseDao extends JpaRepository<QuizResponse, Long> {
    
    // 【核心防呆】核心檢核：檢查該 Email 是否已經填過這份問卷
    boolean existsByQuizIdAndUserEmail(Long quizId, String userEmail);
    
    // 會員專區：查詢特定使用者的歷史填答紀錄（依時間倒序）
    List<QuizResponse> findByUserEmailOrderBySubmittedAtDesc(String userEmail);
    
    // 後台統計：計算這份問卷總共有多少人填寫
    long countByQuizId(Long quizId);
}