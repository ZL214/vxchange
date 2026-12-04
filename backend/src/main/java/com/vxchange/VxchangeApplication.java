package com.vxchange;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.io.File;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.vxchange.mapper")
public class VxchangeApplication {
    public static void main(String[] args) {
        // SQLite 不会自动创建目录，先建好 data 目录再启动
        new File("./data").mkdirs();
        SpringApplication.run(VxchangeApplication.class, args);
    }
}
