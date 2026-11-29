package xyz.kuailemao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 博客后端启动类
 *
 * TODO: 学习过程中按需开启以下注解：
 *  - @EnableScheduling  开启 Spring 定时任务
 *  - @MapperScan("xyz.kuailemao.mapper") 扫描 Mapper（如果用 @Mapper 注解可省略）
 */
@SpringBootApplication
public class BlogBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlogBackendApplication.class, args);
    }
}
