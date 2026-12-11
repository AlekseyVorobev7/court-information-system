package com.example.court.configuration;
import com.example.court.model.*;
import com.example.court.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import java.util.Set;
@Component @RequiredArgsConstructor public class AppInitializer {
 private final UserRepository users; private final PasswordEncoder encoder;
 @PostConstruct public void init() {
  add("admin@example.com","admin",Role.ADMIN);
  add("clerk@example.com","clerk",Role.CLERK);
  add("viewer@example.com","viewer",Role.VIEWER);
 }
 private void add(String email,String password,Role role) {
  if(users.existsByEmail(email)) return;
  User u=new User(); u.setEmail(email); u.setPassword(encoder.encode(password)); u.setRoles(Set.of(role)); users.save(u);
 }
}
