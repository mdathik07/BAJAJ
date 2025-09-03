package com.example.demo;

import org.springframework.boot.ApplicationRunner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.reactive.function.client.WebClient;
//import com.example.*;

import com.example.demo.service.Orchestrator;
//@SpringBootApplication
//public class BajajApplication {
//
//	public static void main(String[] args) {
//		SpringApplication.run(BajajApplication.class, args);
//	}
//
//}
@SpringBootApplication
public class BajajApplication {
  public static void main(String[] args) { SpringApplication.run(BajajApplication.class, args); }

  @Bean WebClient webClient(WebClient.Builder b) { return b.build(); }
  @Bean ApplicationRunner runner(Orchestrator o) { return args -> o.runFlow(); }
}
