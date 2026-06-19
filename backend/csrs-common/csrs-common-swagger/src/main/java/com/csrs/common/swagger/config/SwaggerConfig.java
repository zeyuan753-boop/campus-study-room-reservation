package com.csrs.common.swagger.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 3 统一文档配置
 *
 * @author CSRS Team
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("校园自习室预约系统 (CSRS) API 文档")
                .description("Campus Study Room Reservation System — 自习室预约、签到签退、违规管理、AI 推荐")
                .version("1.0.0")
                .contact(new Contact().name("CSRS Team").email("support@csrs.com")));
    }
}
