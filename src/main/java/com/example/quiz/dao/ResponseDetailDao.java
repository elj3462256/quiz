package com.example.quiz.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.quiz.entity.ResponseDetail;

@Repository
public interface ResponseDetailDao extends JpaRepository<ResponseDetail, Long> {

    // 依填寫主檔 (QuizResponse) 的 ID 取得所有細項回答
    List<ResponseDetail> findByResponseId(Long responseId);

    // 統計特定題目選取某個選項的次數 (用於統計圖表)
    long countByQuestionIdAndOptionId(Long questionId, Long optionId);

    // 依據問題 ID 取得所有填寫結果 (用於統計文字分析或單題統計)
    List<ResponseDetail> findByQuestionId(Long questionId);
}