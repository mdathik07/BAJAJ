package com.example.demo.service;

import org.springframework.http.MediaType;
import java.nio.file.Files;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpHeaders;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
@Service
public class Orchestrator {
  private final WebClient webClient;
  private final ObjectMapper om = new ObjectMapper();

  @Value("${app.name}") String name;
  @Value("${app.regNo}") String regNo;
  @Value("${app.email}") String email;
  @Value("${app.db.vendor:postgres}") String dbVendor;

  private static final String GEN_URL = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";
  private static final String SUBMIT_URL = "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";

  public Orchestrator(WebClient webClient) { this.webClient = webClient; }

  public void runFlow() throws Exception {
    String genResp = webClient.post()
      .uri(GEN_URL).contentType(MediaType.APPLICATION_JSON)
      .bodyValue(Map.of("name", name, "regNo", regNo, "email", email))
      .retrieve().bodyToMono(String.class).block();

    JsonNode root = om.readTree(genResp);
    String webhook = root.path("webhook").asText();
    String accessToken = root.path("accessToken").asText();

    String digits = regNo.replaceAll("\\D", "");
    String last2 = digits.length() >= 2 ? digits.substring(digits.length()-2) : digits;
    boolean odd = (Integer.parseInt(last2.isEmpty() ? "0" : last2) % 2) == 1;

    String finalQuery = odd ? buildQ1SQL(dbVendor) : "SELECT /* TODO: Q2 SQL */ 1;";
    Files.writeString(Path.of("result.sql"), finalQuery);

    Map<String,String> body = Map.of("finalQuery", finalQuery);
    String resp = webClient.post().uri(SUBMIT_URL)
      .contentType(MediaType.APPLICATION_JSON)
      .header(HttpHeaders.AUTHORIZATION, accessToken)
      .bodyValue(body).retrieve().bodyToMono(String.class).block();
    System.out.println("Submitted: " + resp);

    if (webhook != null && !webhook.isBlank()) {
      String resp2 = webClient.post().uri(webhook)
        .contentType(MediaType.APPLICATION_JSON)
        .header(HttpHeaders.AUTHORIZATION, accessToken)
        .bodyValue(body).retrieve().bodyToMono(String.class).block();
      System.out.println("Webhook submitted: " + resp2);
    }
  }

  private String buildQ1SQL(String vendor) {
    if ("mysql".equalsIgnoreCase(vendor)) {
      return """
        SELECT
          p.amount AS salary,
          CONCAT(e.first_name, ' ', e.last_name) AS name,
          TIMESTAMPDIFF(YEAR, e.dob, CURDATE()) AS age,
          d.department_name
        FROM payments p
        JOIN employee e ON e.emp_id = p.emp_id
        JOIN department d ON d.department_id = e.department
        WHERE DAYOFMONTH(p.payment_time) <> 1
        ORDER BY p.amount DESC
        LIMIT 1;
      """;
    }
    return """
      SELECT
        p.amount AS salary,
        e.first_name || ' ' || e.last_name AS name,
        EXTRACT(YEAR FROM age(CURRENT_DATE, e.dob))::int AS age,
        d.department_name
      FROM payments p
      JOIN employee e ON e.emp_id = p.emp_id
      JOIN department d ON d.department_id = e.department
      WHERE EXTRACT(DAY FROM p.payment_time) <> 1
      ORDER BY p.amount DESC
      LIMIT 1;
    """;
  }
}

