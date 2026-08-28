package com.example.oldcaresys.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI 三分组、JWT Bearer 调试入口和统一错误响应说明。 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI eldercareOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI 智能养老社区管理系统 API")
                        .version("1.0.0")
                        .description("\u8ba4\u8bc1\u3001\u4f1a\u5458\u7aef\u548c\u7ba1\u7406\u7aef\u540e\u7aef\u63a5\u53e3\u3002\n\n"
                                + "受保护接口请在 Swagger UI 右上角 Authorize 中填入 Access Token，"
                                + "不需要手动添加 Bearer 前缀。")
                        .contact(new Contact().name("项目后端")))
                .components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme()
                                .name("Authorization")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("登录后返回的 Access Token，不能使用 Refresh Token。")));
    }

    @Bean
    public GroupedOpenApi authenticationApi() {
        return GroupedOpenApi.builder()
                .group("01-authentication")
                .pathsToMatch("/login/**")
                .addOperationCustomizer(commonResponses(false))
                .build();
    }

    @Bean
    public GroupedOpenApi memberApi() {
        return GroupedOpenApi.builder()
                .group("02-member")
                .pathsToMatch("/api/member/**", "/api/reports/**")
                .addOpenApiCustomizer(openApi -> openApi.addSecurityItem(
                        new SecurityRequirement().addList(BEARER_AUTH)))
                .addOperationCustomizer(commonResponses(true))
                .build();
    }

    @Bean
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
                .group("03-admin")
                .pathsToMatch("/api/admin/**")
                .addOpenApiCustomizer(openApi -> openApi.addSecurityItem(
                        new SecurityRequirement().addList(BEARER_AUTH)))
                .addOperationCustomizer(commonResponses(true))
                .build();
    }

    /** 统一补充全局异常处理器可能返回的主要错误码。 */
    private OperationCustomizer commonResponses(boolean secured) {
        return (Operation operation, org.springframework.web.method.HandlerMethod handlerMethod) -> {
            if (operation.getResponses() == null) {
                operation.setResponses(new ApiResponses());
            }
            operation.getResponses().addApiResponse("400", response("请求参数或业务校验失败"));
            operation.getResponses().addApiResponse("404", response("业务资源不存在"));
            operation.getResponses().addApiResponse("429", response("接口限流，请关注 Retry-After 响应头"));
            operation.getResponses().addApiResponse("500", response("系统内部异常"));
            if (secured) {
                operation.getResponses().addApiResponse("401", response("未携带 Access Token 或 Token 无效"));
                operation.getResponses().addApiResponse("403", response("已登录，但当前角色或资源归属不允许访问"));
            }
            return operation;
        };
    }

    private ApiResponse response(String description) {
        return new ApiResponse().description(description);
    }
}
