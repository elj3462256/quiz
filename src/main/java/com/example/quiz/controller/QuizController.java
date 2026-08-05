package com.example.quiz.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.quiz.dao.UserDao;
import com.example.quiz.dto.ApiResponse;
import com.example.quiz.dto.FillQuizRequest;
import com.example.quiz.dto.QuestionResponse;
import com.example.quiz.dto.QuizDeleteRequest;
import com.example.quiz.dto.QuizRequest;
import com.example.quiz.dto.QuizResponseDto;
import com.example.quiz.dto.QuizStatResponse;
import com.example.quiz.dto.QuizSubmissionResponse;
import com.example.quiz.dto.UserLoginRequest;
import com.example.quiz.dto.UserRegisterRequest;
import com.example.quiz.entity.User;
import com.example.quiz.service.QuizService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {
	@Autowired
	private QuizService quizService;

	/**
    * 1. 新增問卷 (僅回傳成功/失敗訊息)
    * POST /api/quiz/create
    */
	@PostMapping("/create")
	public ResponseEntity<ApiResponse> createQuiz(@Valid @RequestBody QuizRequest request) {
		quizService.createQuiz(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Quiz created successfully!!"));
	}

	/**
	 * 2. 更新問卷 (僅回傳成功/失敗訊息)
	 *  POST /api/quiz/update
	 */
	@PostMapping("/update")
	public ResponseEntity<ApiResponse> updateQuiz(
			@Valid @RequestBody QuizRequest request) {
		   quizService.updateQuiz(request);
	       return ResponseEntity.ok(ApiResponse.success("Quiz updated successfully!!"));
	   }
	/**
	 * 3. 取得所有的問卷列表 (僅問卷，不含問題與選項) GET /api/quiz/get-all
	 */
	@GetMapping("/get-all")
	public ResponseEntity<List<QuizResponseDto>> getAllQuizzes() {
		List<QuizResponseDto> quizzes = quizService.getAllQuizzesWithoutQuestions();
		return ResponseEntity.ok(quizzes);
	}

	/**
	 * 4. 根據問卷 id 取得對應的問題內容以及選項 GET /api/quiz/{id}/questions
	 */
	@GetMapping("/{id}/questions")
	public ResponseEntity<List<QuestionResponse>> getQuestionsByQuizId(@PathVariable("id") Long id) {
		List<QuestionResponse> questions = quizService.getQuestionsByQuizId(id);
		return ResponseEntity.ok(questions);
	}
	/**
	    * 5. 批次刪除問卷
	    * POST /api/quiz/delete
	    */
	   @PostMapping("/delete")
	   public ResponseEntity<ApiResponse> deleteQuizzes(//
	   		@Valid @RequestBody QuizDeleteRequest request) {
	       quizService.deleteQuizzes(request.getQuizIds());
	       return ResponseEntity.ok(ApiResponse.success("Quizzes deleted successfully!!"));
	   }
	   /**
	    * 6. 填寫並提交問卷
	    * POST /api/quiz/fill
	    */
	   @PostMapping("/fill")
	   public ResponseEntity<ApiResponse> fillQuiz(@Valid @RequestBody FillQuizRequest request) {
	       quizService.fillQuiz(request);
	       return ResponseEntity.status(HttpStatus.CREATED)
	               .body(ApiResponse.success("Quiz submitted successfully!!"));
	   }
	   /**
	    * 7. 透過問卷 ID 取得該張問卷所有填答者的回答
	    * GET /api/quiz/{id}/submissions
	    */
	   @GetMapping("/{id}/submissions")
	   public ResponseEntity<List<QuizSubmissionResponse>> getQuizSubmissions(//
	   		@PathVariable("id") Long id) {
	       List<QuizSubmissionResponse> submissions = quizService.getQuizSubmissions(id);
	       return ResponseEntity.ok(submissions);
	   }
	   
	   /**
	    * 8. 取得問卷統計結果
	    * GET /api/quiz/{id}/statistics
	    */
	   @GetMapping("/{id}/statistics")
	   public ResponseEntity<QuizStatResponse> getQuizStatistics(@PathVariable("id") Long id) {
	       QuizStatResponse statistics = quizService.getQuizStatistics(id);
	       return ResponseEntity.ok(statistics);
	   }
	   
		// 1. 注入你現有的 UserDao，以便直接把資料存入 user 資料表
		@Autowired
		private UserDao userDao;

		/**
		 * 9. 使用者註冊新帳號 (含 Email 重複安全檢查)
		 * POST /api/quiz/register
		 */
		@PostMapping("/register")
		public ResponseEntity<ApiResponse> registerUser(@Valid @RequestBody UserRegisterRequest request) {
			
			// 🔴 【新增防禦】利用內建方法檢查 Email 是否已被註冊過
			if (userDao.existsByEmail(request.getEmail())) {
				// 如果重複，直接回傳 400 錯誤與自訂的貼心提示訊息，不讓程式碼往下崩潰
				return ResponseEntity.status(HttpStatus.BAD_REQUEST)
						.body(ApiResponse.failure("該電子郵件已被註冊，請更換其他 Email！"));
			}

			// 如果沒重複，順利進行封裝與寫入
			User newUser = new User();
			newUser.setName(request.getName());
			newUser.setPhone(request.getPhone());
			newUser.setPassword(request.getPassword());
			newUser.setEmail(request.getEmail());
			newUser.setAge(request.getAge());
			newUser.setCreatedAt(LocalDateTime.now());

			userDao.save(newUser);

			return ResponseEntity.status(HttpStatus.CREATED)
					.body(ApiResponse.success("User registered successfully!!"));
		}
		/**
		 * 10. 使用者登入驗證 (比對 MySQL 資料庫帳密)
		 * POST /api/quiz/login
		 */
		@PostMapping("/login")
		public ResponseEntity<ApiResponse> loginUser(@Valid @RequestBody UserLoginRequest request) {
			// 1. 根據 Email 尋找使用者
			User user = userDao.findByEmail(request.getEmail())
					.orElseThrow(() -> new IllegalArgumentException("該電子郵件尚未註冊！！"));

			// 2. 比對明文密碼是否一致 (實務上建議用 BCrypt，此處配合你目前的資料表原始結構)
			if (!user.getPassword().equals(request.getPassword())) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.body(ApiResponse.failure("密碼輸入錯誤，請重新確認！！"));
			}

			// 3. 驗證成功，將使用者的 name 封裝進 ApiResponse 回傳給前端
			return ResponseEntity.ok(ApiResponse.success("登入成功！！", user.getName()));
		}
}
