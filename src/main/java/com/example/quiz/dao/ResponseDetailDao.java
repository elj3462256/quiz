package com.example.quiz.dao;

import java.util.List;
import java.util.Map;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.quiz.entity.ResponseDetail;

@Repository
public interface ResponseDetailDao extends JpaRepository<ResponseDetail, Long> {
    
    // 查看明細：撈出某次填答的所有題目答案
    List<ResponseDetail> findByQuizResponseId(Long responseId);

    // 【統計神隊友】傳入問題 ID，直接統計該題各選項的得票數
    @Query("SELECT rd.questionOption.id AS optionId, COUNT(rd.id) AS voteCount " +
           "FROM ResponseDetail rd " +
           "WHERE rd.question.id = :questionId " +
           "GROUP BY rd.questionOption.id")
    List<Map<String, Object>> countVotesByQuestionId(@Param("questionId") Long questionId);
}