package com.example.court.web;
import org.springframework.stereotype.Controller; import org.springframework.web.bind.annotation.GetMapping;
@Controller public class HomeController {
 @GetMapping("/") public String home(){return "home";}
 @GetMapping("/login") public String login(){return "login";}
 @GetMapping("/access-denied") public String denied(){return "access-denied";}
 @GetMapping("/about") public String about(){return "about";}
}
