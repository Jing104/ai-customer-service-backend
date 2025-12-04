package com.jing.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.*;
import springfox.documentation.service.*;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.oas.annotations.EnableOpenApi;

@Configuration
@EnableOpenApi
public class SwaggerConfig {

    @Bean
    public Docket baseApi() {
        return new Docket(DocumentationType.OAS_30)
                .apiInfo(apiInfo())
                .select()
                // 扫描你的业务 controller 根包（可以写 com.jing.service 或更具体）
                .apis(RequestHandlerSelectors.basePackage("com.jing"))
                .paths(PathSelectors.any())
                .build();
    }

    private ApiInfo apiInfo() {
        return new ApiInfoBuilder()
                .title("AI Customer Service 接口文档")
                .description("Knife4j 接口说明文档（共用配置）")
                .version("1.0.0")
                .build();
    }
}
