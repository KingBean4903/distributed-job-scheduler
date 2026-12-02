package com.example.demo.benchmark;

import javax.sql.DataSource;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.zaxxer.hikari.HikariDataSource;

@Configuration
@EnableConfigurationProperties(BenchmarkProperties.class)
public class BenchmarkConfiguration {
	
	@Bean
	BenchmarkWorkerMetrics benchmarkWorkerMetrics() {
		return new BenchmarkWorkerMetrics();
	}
	
	
	@Bean
	BenchmarkMetricsCollector benchmarkMetricsCollector(
			DataSource dataSource,
			HikariDataSource hikari,
			BenchmarkWorkerMetrics workers) {
		
		return new BenchmarkMetricsCollector(
				dataSource,
				hikari,
				workers);
	}
	

}
