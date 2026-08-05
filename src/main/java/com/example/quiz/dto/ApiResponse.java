package com.example.quiz.dto;

public class ApiResponse {
	private boolean success;
	private String message;
	private Object data;

	public ApiResponse(boolean success, String message) {
		super();
		this.success = success;
		this.message = message;
	}
	public boolean isSuccess() {
		return success;
	}
	public void setSuccess(boolean success) {
		this.success = success;
	}
	public String getMessage() {
		return message;
	}
	public void setMessage(String message) {
		this.message = message;
	}
	public static ApiResponse success(String message) {
		return new ApiResponse(true, message);
	}
	public static ApiResponse failure(String message) {
		return new ApiResponse(false, message);
	}
	public static ApiResponse success(String message, Object data) {
	    ApiResponse response = new ApiResponse(true, message);
	    response.setSuccess(true);
	    response.setMessage(message);
	    response.setData(data); // 或是對應你內部儲存物件的變數欄位
	    return response;
	}
	private void setData(Object data) {
	    this.data = data;

	}
	public Object getData() {
	    return data;
	}
}

