package com.hrmanagement.hrms_frontend.config;
import java.time.Duration;
import java.net.http.HttpClient;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
@Configuration public class
AppConfig {
 @Bean RestClient hrClient(@Value("${hr.api.base-url}") String base){
  var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
  factory.setReadTimeout(Duration.ofSeconds(15));
  return RestClient.builder().baseUrl(base.replaceAll("/+$", "")).requestFactory(factory).build();
 }
}
