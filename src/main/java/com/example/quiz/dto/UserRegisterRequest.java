package com.example.quiz.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class UserRegisterRequest {
	  @NotBlank(message = "姓名不能為空!!")
	    private String name;

	    @NotBlank(message = "電話不能為空!!")
	    private String phone;

	    @NotBlank(message = "密碼不能為空!!")
	    private String password;

	    @NotBlank(message = "Email 不能為空!!")
	    @Email(message = "Email 格式不正確!!")
	    private String email;

	    @NotNull(message = "年齡不能為空!!")
	    private Integer age;

	    // Getters and Setters...
	    public String getName() { return name; }
	    public void setName(String name) { this.name = name; }
	    public String getPhone() { return phone; }
	    public void setPhone(String phone) { this.phone = phone; }
	    public String getPassword() { return password; }
	    public void setPassword(String password) { this.password = password; }
	    public String getEmail() { return email; }
	    public void setEmail(String email) { this.email = email; }
	    public Integer getAge() { return age; }
	    public void setAge(Integer age) { this.age = age; }
}
