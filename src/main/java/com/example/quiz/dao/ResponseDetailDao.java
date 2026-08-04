package com.example.quiz.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.quiz.entity.ResponseDetail;

@Repository
public interface ResponseDetailDao extends JpaRepository<ResponseDetail, Long> {

	/* 依據 response_id 查出該次提交的所有回答細節 */
	@Query(value = "SELECT * FROM response_detail WHERE response_id = ?1", nativeQuery = true)
	public List<ResponseDetail> findByResponseId(Long responseId);

    // 統計特定題目選取某個選項的次數 (用於統計圖表)
    long countByQuestionIdAndOptionId(Long questionId, Long optionId);

    // 依據問題 ID 取得所有填寫結果 (用於統計文字分析或單題統計)
    List<ResponseDetail> findByQuestionId(Long questionId);
    @Modifying
	@Query(value = "INSERT INTO response_detail (response_id, question_id, option_id, answer_text) "//
			+ " VALUES (:responseId, :questionId, :optionId, :answerText)", nativeQuery = true)
	public void insertDetail(//
			@Param("responseId") Long responseId, //
			@Param("questionId") Long questionId, //
			@Param("optionId") Long optionId, //
			@Param("answerText") String answerText);

}