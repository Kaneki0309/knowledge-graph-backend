package com.knowledgegraph;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.knowledgegraph.mapper")
public class KnowledgeGraphBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(KnowledgeGraphBackendApplication.class, args);
    }
}
