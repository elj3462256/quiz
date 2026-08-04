package com.example.quiz.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
    @Modifying
    @Query(value = "INSERT INTO quiz_response (quiz_id, user_email) " //
    		+ " VALUES (:quizId, :userEmail)", nativeQuery = true)
    public void insertQuizResponse(//
    		@Param("quizId") Long quizId, //
    		@Param("userEmail") String userEmail);
    @Query(value = "SELECT LAST_INSERT_ID()", nativeQuery = true)
    public Long getLastInsertedId();
    
    /* 依據問卷 ID 查出所有填答紀錄 (依提交時間遞減排序) */
	@Query(value = "SELECT * FROM quiz_response WHERE quiz_id = ?1 " //
			+ " ORDER BY submitted_at DESC", nativeQuery = true)
	public List<QuizResponse> findByQuizId(Long quizId);

}