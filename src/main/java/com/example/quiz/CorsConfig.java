package com.example.quiz;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**") // 允許專案內所有的 API 路徑
                        .allowedOrigins("http://localhost:4200") // 允許前端 Angular 的網址存取
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允許所有常見的 HTTP 動作
                        .allowedHeaders("*") // 允許所有的 Header 請求頭
                        .allowCredentials(true); // 允許傳送 Cookie 等驗證資訊
            }
        };
    }
}