package com.example.quiz.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import com.example.quiz.dao.QuestionDao;
import com.example.quiz.dao.QuestionOptionDao;
import com.example.quiz.dao.QuizDao;
import com.example.quiz.dao.QuizResponseDao;
import com.example.quiz.dao.ResponseDetailDao;
import com.example.quiz.dto.AnswerDetail;
import com.example.quiz.dto.FillQuizRequest;
import com.example.quiz.dto.OptionDetail;
import com.example.quiz.dto.OptionRequest;
import com.example.quiz.dto.OptionResponse;
import com.example.quiz.dto.OptionStatDto;
import com.example.quiz.dto.QuestionAnswerRequest;
import com.example.quiz.dto.QuestionRequest;
import com.example.quiz.dto.QuestionResponse;
import com.example.quiz.dto.QuestionStatDto;
import com.example.quiz.dto.QuizRequest;
import com.example.quiz.dto.QuizResponseDto;
import com.example.quiz.dto.QuizStatResponse;
import com.example.quiz.dto.QuizSubmissionResponse;
import com.example.quiz.entity.Question;
import com.example.quiz.entity.QuestionOption;
import com.example.quiz.entity.Quiz;
import com.example.quiz.entity.QuizResponse;
import com.example.quiz.entity.ResponseDetail;
import com.example.quiz.enums.QuestionType;
@Service
public class QuizService {
	@Autowired
	private QuizDao quizDao;
	@Autowired
	private QuestionDao questionDao;
	@Autowired
	private QuestionOptionDao questionOptionDao;
	@Autowired
	private QuizResponseDao quizResponseDao;
	@Autowired
	private ResponseDetailDao responseDetailDao;
	/**
	 * 1. 新增問卷 (不需回傳完整問卷，成功即結束)
	 */
	@Transactional(rollbackFor = Exception.class)
	public void createQuiz(QuizRequest request) {
		validateQuizTime(request);
		// 1. 新增 Quiz
		quizDao.insertQuiz(request.getTitle(), request.getDescription(), request.getStartDate(), request.getEndDate(),
				request.getIsPublished());
		Long newQuizId = quizDao.getLastInsertedId();
		// 2. 寫入所有問題與選項
		saveQuestionsAndOptions(newQuizId, request.getQuestions());
	}
	/**
	 * 2. 更新問卷 (Request 包含問卷以及對應的所有問題與選項)
	 */
	@Transactional
	public void updateQuiz(QuizRequest request) {
		validateQuizTime(request);
		// 更新一定要有 quiz_id
		Long id = request.getId();
		if (id == null || id <= 0) {
			throw new RuntimeException("Quiz not found with id: " + id);
		}
		// 1. 更新 Quiz 本體
		int updatedRows = quizDao.updateQuiz(id, request.getTitle(), request.getDescription(), request.getStartDate(),
				request.getEndDate(), request.getIsPublished());
		if (updatedRows == 0) {
			throw new RuntimeException("Quiz not found with id: " + id);
		}
		/* 先刪除舊的，再新增更新的 */
		// 2. 刪除舊有選項與問題
		questionOptionDao.deleteByQuizId(id);
		questionDao.deleteByQuizId(id);
		// 3. 重新新增問題與選項
		saveQuestionsAndOptions(id, request.getQuestions());
	}
	/**
	 * 3. 取得所有的問卷列表 (僅問卷，沒有問題內容以及選項)
	 */
	@Transactional(readOnly = true)
	public List<QuizResponseDto> getAllQuizzesWithoutQuestions() {
		List<Quiz> quizzes = quizDao.findAllQuizzes();
		return quizzes.stream().map(quiz -> {
			QuizResponseDto dto = new QuizResponseDto();
			dto.setId(quiz.getId());
			dto.setTitle(quiz.getTitle());
			dto.setDescription(quiz.getDescription());
			dto.setStartDate(quiz.getStartDate());
			dto.setEndDate(quiz.getEndDate());
			dto.setIsPublished(quiz.getIsPublished());
			dto.setQuestions(null); // 不回傳問題與選項
			return dto;
		}).collect(Collectors.toList());
	}
	/**
	 * 4. 根據問卷 id 取得對應的問題內容以及選項
	 */
	@Transactional(readOnly = true)
	public List<QuestionResponse> getQuestionsByQuizId(Long quizId) {
		quizDao.findQuizById(quizId).orElseThrow(() -> new RuntimeException("Quiz not found with id: " + quizId));
		List<Question> questions = questionDao.findByQuizId(quizId);
		return questions.stream().map(this::convertToQuestionDto).collect(Collectors.toList());
	}
	/**
	 * 5. 批次刪除問卷（包含對應的問題與選項）
	 */
	@Transactional(rollbackFor = Exception.class)
	public void deleteQuizzes(List<Long> quizIds) {
		// 1. 刪除這些問卷對應的所有選項
		questionOptionDao.deleteByQuizIds(quizIds);
		// 2. 刪除這些問卷對應的所有問題
		questionDao.deleteByQuizIds(quizIds);
		// 3. 刪除問卷本體
		int deletedCount = quizDao.deleteByQuizIds(quizIds);
		if (deletedCount == 0) {
			throw new RuntimeException("No quizzes were found to delete!!");
		}
	}
	/**
	 * 6. 填寫並提交問卷
	 */
	@Transactional(rollbackFor = Exception.class)
	public void fillQuiz(FillQuizRequest request) {
		// 1. 檢查問卷是否存在與發布狀態
		/*
		 * orElseThrow 是 Optional 提供的方法，意思是: 如果容器裡面有資料，就把 Quiz 物件拿出來；
		 * 如果容器裡面是空的(沒找到資料)，就執行括號裡面的程式碼，拋出例外
		 */
		Quiz quiz = quizDao.findQuizById(request.getQuizId())
				.orElseThrow(() -> new RuntimeException("Quiz not found with id: " + request.getQuizId()));
		/*
		 * 安全的布林值比較: 是種防止 NullPointerException 的寫法； 如果傳入 true --> 回傳 true； 如果傳入 false
		 * --> 回傳 false； 如果傳入 null --> 不會報錯，直接回傳 false
		 */
		if (!Boolean.TRUE.equals(quiz.getIsPublished())) {
			throw new IllegalArgumentException("This quiz is not published yet!!");
		}
		// 2. 檢查問卷可填寫時間
		LocalDate now = LocalDate.now();
		if (now.isBefore(quiz.getStartDate())) {
			throw new IllegalArgumentException("This quiz has not started yet!!");
		}
		if (now.isAfter(quiz.getEndDate())) {
			throw new IllegalArgumentException("This quiz has already ended!!");
		}
		// 3. 檢查必填欄位與答案合法性
		List<Question> questions = questionDao.findByQuizId(quiz.getId());
		validateFillAnswers(questions, request.getAnswers());
		// 4. 寫入 quiz_response (主表)
		// 註：若此 Email 在此 Quiz 已填過，會觸發 uk_quiz_user 唯一約束並拋出 Database Exception
		quizResponseDao.insertQuizResponse(request.getQuizId(), request.getUserEmail());
		Long responseId = quizResponseDao.getLastInsertedId();
		// 5. 寫入 response_detail (明細表)
		saveResponseDetails(responseId, request.getAnswers());
	}
	/**
	    * 7. 透過問卷 ID 取得所有填答者的回答紀錄 (含所有選項及勾選狀態)
	    */
	   @Transactional(readOnly = true)
	   public List<QuizSubmissionResponse> getQuizSubmissions(Long quizId) {
	       // 1. 驗證問卷是否存在
	       quizDao.findQuizById(quizId)
	               .orElseThrow(() -> new RuntimeException("Quiz not found with id: " + quizId));
	       // 2. 取得該問卷的所有問題與對應選項(預先載入，防範效能問題)
	       List<Question> questions = questionDao.findByQuizId(quizId);
	      
	       // 建立每個 questionId 對應的 Option List Map
	       Map<Long, List<QuestionOption>> questionOptionsMap = questions.stream()
	               .collect(Collectors.toMap(
	                       Question::getId,
	                       q -> questionOptionDao.findByQuestionId(q.getId())
	               ));
	       // 3. 取得該問卷的所有填答紀錄主表
	       List<QuizResponse> quizResponses = quizResponseDao.findByQuizId(quizId);
	       // 4. 將該問卷的所有填答紀錄組合成 Response
	       return quizResponses.stream().map(response -> {
	           QuizSubmissionResponse subDto = new QuizSubmissionResponse();
	           subDto.setResponseId(response.getId());
	           subDto.setQuizId(quizId);
	           subDto.setUserEmail(response.getUserEmail());
	           subDto.setSubmittedAt(response.getSubmittedAt());
	           // 查出該次提交的所有 detail
	           List<ResponseDetail> details = responseDetailDao.findByResponseId(response.getId());
	           // 依 questionId 分組明細 (一題可能多選，對應多筆 ResponseDetail)
	           Map<Long, List<ResponseDetail>> detailMap = details.stream()
	                   .collect(Collectors.groupingBy(ResponseDetail::getQuestionId));
	           // 針對問卷的每一題，產生作答結果 AnswerDetail
	           List<AnswerDetail> answerDetails = questions.stream().map(q -> {
	               AnswerDetail ansDetail = new AnswerDetail();
	               ansDetail.setQuestionId(q.getId());
	               ansDetail.setQuestionNum(q.getQuestionNum());
	               ansDetail.setQuestionTitle(q.getTitle());
	               ansDetail.setQuestionType(q.getType());
	               List<ResponseDetail> userDetails = detailMap.getOrDefault(q.getId(), Collections.emptyList());
	               // 選擇題
	               if (q.getType() == QuestionType.SINGLE || q.getType() == QuestionType.MULTI) {
	                   // 收集使用者勾選的 option_id 集合
	                   Set<Long> selectedOptionIds = userDetails.stream()
	                           .map(ResponseDetail::getOptionId)
	                           .filter(Objects::nonNull)
	                           .collect(Collectors.toSet());
	                   // 取得該題所有標準選項，並計算 isSelected
	                   List<QuestionOption> options = questionOptionsMap.getOrDefault(q.getId(), Collections.emptyList());
	                   List<OptionDetail> optionDtos = options.stream().map(opt ->
	                   new OptionDetail(
	                    		   opt.getId(),
	                               opt.getOptionCode(),
	                               opt.getOptionText(),
	                               selectedOptionIds.contains(opt.getId()) // 是否被選取
	                       )
	                   ).collect(Collectors.toList());
	                   ansDetail.setOptions(optionDtos);
	                   ansDetail.setAnswerText(null);
	               } else if (q.getType() == QuestionType.TEXT) {
	                   // 文字題直接取得 answerText
	                   String text = userDetails.stream()
	                           .map(ResponseDetail::getAnswerText)
	                           .filter(Objects::nonNull) // 過濾: 只保留 nonNull 的值
	                           .findFirst() // 取得過濾後第一筆 onNull 的資料
	                           .orElse(null); // 如果過濾後沒有任何有效值，就回傳 null
	                   ansDetail.setOptions(null);
	                   ansDetail.setAnswerText(text);
	               }
	               return ansDetail;
	           }).collect(Collectors.toList());
	           subDto.setAnswers(answerDetails);
	           return subDto;
	       }).collect(Collectors.toList());
	   }

	   /**
	    * 8. 取得問卷的統計分析結果
	    */
	   @Transactional(readOnly = true)
	   public QuizStatResponse getQuizStatistics(Long quizId) {
	       // 1. 驗證問卷是否存在
	       Quiz quiz = quizDao.findQuizById(quizId)
	               .orElseThrow(() -> new RuntimeException("Quiz not found with id: " + quizId));
	       // 2. 取得該問卷的所有填答紀錄主表 (計算總填答人數)
	       List<QuizResponse> quizResponses = quizResponseDao.findByQuizId(quizId);
	       long totalRespondents = quizResponses.size();
	       // 3. 取得該問卷的所有問題與選項
	       List<Question> questions = questionDao.findByQuizId(quizId);
	       // 4. 收集所有填答細節
	       // 先收集所有的 responseId
	       List<Long> responseIds = quizResponses.stream()
	               .map(QuizResponse::getId)
	               .collect(Collectors.toList());
	       // 如果完全無人填寫，直接回傳全為 0 的統計
	       List<ResponseDetail> allDetails;
	       if (responseIds.isEmpty()) {
	           allDetails = Collections.emptyList();
	       } else {
	           // 查出該問卷所有填答者的回答明細
	           allDetails = responseIds.stream()
	                   .flatMap(resId -> responseDetailDao.findByResponseId(resId).stream())
	                   .collect(Collectors.toList());
	       }
	       // 5. 將明細依據 questionId 分組
	       Map<Long, List<ResponseDetail>> detailsByQuestion = allDetails.stream()
	               .collect(Collectors.groupingBy(ResponseDetail::getQuestionId));
	       // 6. 計算每道題目的統計資料
	       List<QuestionStatDto> questionStats = questions.stream().map(q -> {
	           QuestionStatDto qStat = new QuestionStatDto();
	           qStat.setQuestionId(q.getId());
	           qStat.setQuestionNum(q.getQuestionNum());
	           qStat.setQuestionTitle(q.getTitle());
	           qStat.setQuestionType(q.getType());
	           List<ResponseDetail> qDetails = detailsByQuestion.getOrDefault(q.getId(), Collections.emptyList());
	           if (q.getType() == QuestionType.SINGLE || q.getType() == QuestionType.MULTI) {
	               // 【選擇題】計算選項以及被選擇次數
	               Map<Long, Long> optionCountMap = qDetails.stream()
	                       .filter(d -> d.getOptionId() != null)
	                       .collect(Collectors.groupingBy(ResponseDetail::getOptionId, Collectors.counting()));
	               List<QuestionOption> options = questionOptionDao.findByQuestionId(q.getId());
	              
	               List<OptionStatDto> optionStats = options.stream().map(opt -> {
	               	// count: 該選項被勾選的總次數
	                   long count = optionCountMap.getOrDefault(opt.getId(), 0L);
	                  
	                   // 計算百分比 = (勾選人數 / 總填答人數) * 100
	                   BigDecimal percentage = BigDecimal.ZERO;
	                   if (totalRespondents > 0) {
	                       percentage = BigDecimal.valueOf(count)
	                               .multiply(BigDecimal.valueOf(100))
	                               // BigDecimal.valueOf(totalRespondents): 除數(總填答人數)
	                               // 2: 算出來的百分比會保留到「小數點後第 2 位」
	                               // RoundingMode.HALF_UP: 代表捨入模式為四捨五入
	                               .divide(BigDecimal.valueOf(totalRespondents), 2, RoundingMode.HALF_UP);
	                   }
	                   return new OptionStatDto(
	                           opt.getId(),
	                           opt.getOptionCode(),
	                           opt.getOptionText(),
	                           count,
	                           percentage
	                   );
	               }).collect(Collectors.toList());
	               qStat.setOptionStats(optionStats);
	               qStat.setTextAnswers(null);
	           } else if (q.getType() == QuestionType.TEXT) {
	               // 【簡答題】收集所有文字回答 (過濾空白與 null)
	               List<String> texts = qDetails.stream()
	                       .map(ResponseDetail::getAnswerText)
	                       .filter(t -> t != null && !t.isBlank())
	                       .collect(Collectors.toList());
	               qStat.setOptionStats(null);
	               qStat.setTextAnswers(texts);
	           }
	           return qStat;
	       }).collect(Collectors.toList());
	       // 7. 組裝返回的 Response
	       QuizStatResponse statResponse = new QuizStatResponse();
	       statResponse.setQuizId(quiz.getId());
	       statResponse.setQuizTitle(quiz.getTitle());
	       statResponse.setTotalRespondents(totalRespondents);
	       statResponse.setQuestionStats(questionStats);
	       return statResponse;
	   }

	// ==================== 私有輔助方法 ====================
	private void saveQuestionsAndOptions(Long quizId, List<QuestionRequest> questionRequests) {
		for (QuestionRequest qReq : questionRequests) {
			validateQuestionOptions(qReq);
			questionDao.insertQuestion(quizId, qReq.getQuestionNum(), qReq.getTitle(), qReq.getType().name(),
					qReq.getIsRequired());
			/* 取得新增的最新流水號 */
			Long newQuestionId = questionDao.getLastInsertedId();
			/* 新增選項: 前提是 qReq.getOptions() 不能是 null 或是 空集合 */
			if (!CollectionUtils.isEmpty(qReq.getOptions())) {
				for (OptionRequest oReq : qReq.getOptions()) {
					questionOptionDao.insertOption(newQuestionId, oReq.getOptionCode(), oReq.getOptionText());
				}
			}
		}
	}
	private QuestionResponse convertToQuestionDto(Question question) {
		QuestionResponse qDto = new QuestionResponse();
		qDto.setId(question.getId());
		qDto.setQuestionNum(question.getQuestionNum());
		qDto.setTitle(question.getTitle());
		qDto.setType(question.getType());
		qDto.setIsRequired(question.getIsRequired());
		List<QuestionOption> options = questionOptionDao.findByQuestionId(question.getId());
		List<OptionResponse> oDtos = options.stream().map(o -> {
			OptionResponse oDto = new OptionResponse();
			oDto.setId(o.getId());
			oDto.setOptionCode(o.getOptionCode());
			oDto.setOptionText(o.getOptionText());
			return oDto;
		}).collect(Collectors.toList());
		qDto.setOptions(oDtos);
		return qDto;
	}
	private void validateQuizTime(QuizRequest request) {
		// QuizRequest 已經有檢查 startDate 和 endDate 不能是 null
		// 檢查: 1. 結束日期不能比開始日期早 2. 開始日期不能比今天早(開始日期最早只能是當天)
		// 因為是使用排除法，所以 1. 結束日期比開始日期早 或 2. 開始日期比今天早，就拋出錯誤
		if (request.getEndDate().isBefore(request.getStartDate()) || request.getStartDate().isBefore(LocalDate.now())) {
			throw new IllegalArgumentException("End date cannot be earlier than start date!!");
		}
	}
	private void validateQuestionOptions(QuestionRequest qReq) {
		// 若不是簡答題型(單、多選)，就必須要有選項 ==> 如果非簡答題 且 無選項 ==> 拋出例外
		if (qReq.getType() != QuestionType.TEXT) {
			if (qReq.getOptions() == null || qReq.getOptions().isEmpty()) {
				throw new IllegalArgumentException(
						"Question #" + qReq.getQuestionNum() + " requires at least one option!!");
			}
		}
	}
	private void validateFillAnswers(List<Question> questions, List<QuestionAnswerRequest> answers) {
		/*
		 * 轉成 Map 的原因: 1. 大幅提升執行效率(降低時間複雜度) 2. 直接用 Key 查詢 3. 自動過濾前端傳遞的「重複答案」: (k1, k2)
		 * -> k1 表示 有重複 key 時，保留舊的 key(k1) 對應的值
		 */
		Map<Long, QuestionAnswerRequest> answerMap = answers.stream()
				.collect(Collectors.toMap(QuestionAnswerRequest::getQuestionId, a -> a, (k1, k2) -> k1));
		// 以資料庫的標準題目為基準，逐一檢查使用者的答案是否合規
		for (Question question : questions) {
			QuestionAnswerRequest userAns = answerMap.get(question.getId());
			// 檢查必填題
			if (Boolean.TRUE.equals(question.getIsRequired())) {
				if (userAns == null || isAnswerEmpty(question.getType(), userAns)) {
					throw new IllegalArgumentException("Question #" + question.getQuestionNum() + " is required!!");
				}
			}
			// 如果使用者有傳遞答案，且為選擇題，進行選項合法性檢查
			if (userAns != null
					&& (question.getType() == QuestionType.SINGLE || question.getType() == QuestionType.MULTI)) {
				List<Long> submittedOptionIds = userAns.getOptionIds();
				if (submittedOptionIds != null && !submittedOptionIds.isEmpty()) {
					// 2. 自動去重複（防止重複傳入相同的 option_id，例如 [10, 10, 11, 12, 13]）
					Set<Long> uniqueSubmittedIds = new HashSet<>(submittedOptionIds);
					// 3. 查出資料庫中該題目「真正擁有」的所有 Option IDs
					List<QuestionOption> validOptions = questionOptionDao.findByQuestionId(question.getId());
					Set<Long> validOptionIds = validOptions.stream().map(QuestionOption::getId)
							.collect(Collectors.toSet());
					// 4. 數量與範圍驗證：
					// A. 檢查傳入的選項數量是否超過資料庫該題的選項總數 (例如選項只有 4 個，答案卻有 5 個)
					if (uniqueSubmittedIds.size() > validOptionIds.size()) {
						throw new IllegalArgumentException("Question #" + question.getQuestionNum()
								+ " has invalid/excessive option selections!!");
					}
					// B. 檢查傳入的每一個 option_id 是否真的屬於該題目 (防止偷渡其他題目的 option_id)
					for (Long optionId : uniqueSubmittedIds) {
						if (!validOptionIds.contains(optionId)) {
							throw new IllegalArgumentException("Question #" + question.getQuestionNum()
									+ " contains an invalid option ID: " + optionId);
						}
					}
					// 5. 單選題規則檢查 (不可選超過 1 個不同選項)
					if (question.getType() == QuestionType.SINGLE && uniqueSubmittedIds.size() > 1) {
						throw new IllegalArgumentException(
								"Question #" + question.getQuestionNum() + " is a single-choice question!!");
					}
				}
			}
		}
	}
	// 必填題的檢查: 根據題目的類型（單選、多選或簡答），判斷使用者傳進來的答案內容是否為「空白／未填寫」
	private boolean isAnswerEmpty(QuestionType type, QuestionAnswerRequest ans) {
		// 選擇題(單/多選): 但 optionIds 沒有東西
		if (type == QuestionType.SINGLE || type == QuestionType.MULTI) {
			return ans.getOptionIds() == null || ans.getOptionIds().isEmpty();
		} else if (type == QuestionType.TEXT) {
			// 簡答題: 但卻沒有內容
			return ans.getAnswerText() == null || ans.getAnswerText().isBlank();
		}
		return true;
	}
	private void saveResponseDetails(Long responseId, List<QuestionAnswerRequest> answers) {
		for (QuestionAnswerRequest ans : answers) {
			if (ans.getOptionIds() != null && !ans.getOptionIds().isEmpty()) {
				for (Long optionId : ans.getOptionIds()) {
					responseDetailDao.insertDetail(responseId, ans.getQuestionId(), optionId, null);
				}
			} else if (ans.getAnswerText() != null && !ans.getAnswerText().isBlank()) {
				responseDetailDao.insertDetail(responseId, ans.getQuestionId(), null, ans.getAnswerText());
			}
		}
	}
}


