package com.example.court.web;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.example.court.exception.EntityNotFoundException;
@ControllerAdvice(basePackages="com.example.court.web") public class WebModelAdvice {
 @ModelAttribute public void user(Authentication auth,Model model,jakarta.servlet.http.HttpServletRequest request){
  model.addAttribute("currentPath",request.getRequestURI());
  if(auth==null || !auth.isAuthenticated() || auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)return;
  model.addAttribute("currentUser",auth.getName());
  model.addAttribute("isAdmin",auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")));
  model.addAttribute("canEdit",auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_CLERK")||a.getAuthority().equals("ROLE_ADMIN")));
 }
 @ExceptionHandler(EntityNotFoundException.class) @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NOT_FOUND) public String missing(EntityNotFoundException e,Model model){model.addAttribute("message",e.getMessage());return "not-found";}
 @ExceptionHandler({org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
     org.springframework.web.multipart.MaxUploadSizeExceededException.class,
     IllegalArgumentException.class})
 @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
 public String invalid(Exception e, Model model) {
  model.addAttribute("message", "Некорректные данные. Проверьте поля формы и размер файла (не более 10 МБ).");
  return "request-error";
 }
}

