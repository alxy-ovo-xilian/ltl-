package com.ltl.runclub.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 3 文档配置
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI runclubOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("路跑社群活动组织与签到管理系统 API")
                .description("统一返回 {code,message,data}；401未登录/403无权限用HTTP状态码")
                .version("v1.0"));
    }
}
