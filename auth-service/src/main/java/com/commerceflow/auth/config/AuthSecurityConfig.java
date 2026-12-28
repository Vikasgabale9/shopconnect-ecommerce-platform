package com.commerceflow.auth.config;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class AuthSecurityConfig {
  @Bean SecretKey jwtSecretKey(@Value("${commerceflow.security.jwt-secret}") String secret){
    byte[] bytes=secret.getBytes(StandardCharsets.UTF_8);
    if(bytes.length<32) throw new IllegalStateException("COMMERCEFLOW_JWT_SECRET must contain at least 32 bytes");
    return new SecretKeySpec(bytes,"HmacSHA256");
  }
  @Bean JwtEncoder jwtEncoder(SecretKey key){return new NimbusJwtEncoder(new ImmutableSecret<>(key));}
  @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
  @Bean SecurityFilterChain authFilterChain(HttpSecurity http) throws Exception {
    return http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .authorizeHttpRequests(a->a.requestMatchers("/api/auth/register","/api/auth/login","/actuator/health","/actuator/health/**","/actuator/info","/actuator/prometheus").permitAll().anyRequest().authenticated())
      .build();
  }
}
