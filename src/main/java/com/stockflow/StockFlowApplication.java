package com.stockflow;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
@SpringBootApplication @EnableCaching
public class StockFlowApplication { public static void main(String[] a){ SpringApplication.run(StockFlowApplication.class,a);} }
