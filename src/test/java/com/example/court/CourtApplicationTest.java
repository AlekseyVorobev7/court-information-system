package com.example.court;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
 "spring.datasource.url=jdbc:h2:mem:court;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa",
 "spring.datasource.password=",
 "spring.flyway.default-schema=COURT_SCHEMA",
 "spring.flyway.schemas=COURT_SCHEMA",
 "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureMockMvc
class CourtApplicationTest {
 @Autowired MockMvc mvc;
 @Autowired com.example.court.repository.UserRepository users;

 @Test void publicPagesDoNotRequireLogin() throws Exception {
  mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("home"));
  mvc.perform(get("/login")).andExpect(status().isOk());
  mvc.perform(get("/register")).andExpect(status().isOk());
  mvc.perform(get("/fonts/manrope-regular.ttf")).andExpect(status().isOk());
 }

 @Test void casesStillRequireLogin() throws Exception {
  mvc.perform(get("/cases")).andExpect(status().is3xxRedirection())
    .andExpect(redirectedUrl("/login"));
 }
 @Autowired com.example.court.service.CaseWorkflowService workflow;
 @Autowired com.example.court.repository.CaseEventRepository events;
 @Autowired com.example.court.repository.HearingRepository hearings;

 private com.example.court.model.CourtCase createCase(String number,String judge){
  var c=new com.example.court.model.CourtCase();c.setCaseNumber(number);c.setTitle("Учебное дело");c.setCategory("Гражданское");c.setStatus("Зарегистрировано");c.setJudge(judge);return workflow.saveCase(c);
 }

 @Test @org.springframework.security.test.context.support.WithMockUser(username="secretary",roles="CLERK")
 void scheduleHistoryAndCalendarWorkTogether() throws Exception {
  var c=createCase("CAL-TEST-1","Судья теста");
  var start=java.time.LocalDateTime.of(2028,1,15,10,0);
  var h=workflow.saveHearing(c.getId(),null,start,start.plusHours(1),"Тестовый зал",null,"Стенограмма");
  mvc.perform(get("/calendar").param("month","2028-01")).andExpect(status().isOk()).andExpect(view().name("calendar"))
    .andExpect(content().string(org.hamcrest.Matchers.containsString("CAL-TEST-1")));
  org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("secretary","",java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CLERK"))));
  var other=createCase("CAL-TEST-2","Другой судья");
  org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,()->workflow.saveHearing(other.getId(),null,start.plusMinutes(30),start.plusHours(2),"Тестовый зал",null,null));
  org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,()->workflow.saveHearing(c.getId(),null,start.plusMinutes(30),start.plusHours(2),"Другой зал",null,null));
  workflow.saveHearing(c.getId(),h.getId(),start.plusHours(2),start.plusHours(3),"Тестовый зал",null,"Правка");
  c.setStatus("Рассмотрено");workflow.saveCase(c);
  var history=events.findByCourtCaseIdOrderByOccurredAtDescIdDesc(c.getId());
  org.junit.jupiter.api.Assertions.assertTrue(history.stream().anyMatch(e->e.getTitle().equals("Заседание перенесено")));
  org.junit.jupiter.api.Assertions.assertTrue(history.stream().anyMatch(e->e.getTitle().equals("Изменён статус")));
  org.junit.jupiter.api.Assertions.assertTrue(history.stream().allMatch(e->e.getActor().equals("secretary")));
  mvc.perform(get("/cases/"+c.getId()+"/edit")).andExpect(status().isOk());
  mvc.perform(get("/cases/"+c.getId()+"/hearings/"+h.getId()+"/edit")).andExpect(status().isOk());
  mvc.perform(get("/cases/"+c.getId())).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Движение дела")));
 }

 @Test @org.springframework.security.test.context.support.WithMockUser(roles="VIEWER")
 void viewerCannotScheduleHearings() throws Exception {
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/cases/1/hearings")
    .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
    .param("startsAt","2028-01-15T10:00")).andExpect(status().isForbidden());
  mvc.perform(get("/calendar").param("month","2028-02")).andExpect(status().isOk());
 }

 @Test @org.springframework.security.test.context.support.WithMockUser(roles="ADMIN")
 void administrationAndFormsRender() throws Exception {
  mvc.perform(get("/users")).andExpect(status().isOk());
  mvc.perform(get("/users/new")).andExpect(status().isOk());
  mvc.perform(get("/users/"+users.findByEmail("admin@example.com").orElseThrow().getId()+"/edit")).andExpect(status().isOk());
  mvc.perform(get("/cases/new")).andExpect(status().isOk());
  mvc.perform(get("/cases/statistics")).andExpect(status().isOk());
  mvc.perform(get("/about")).andExpect(status().isOk());
 }

 @Test void swaggerIsPublicAndApiRequiresAuthentication() throws Exception {
  mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
    .andExpect(jsonPath("$.paths['/api/v1/cases']").exists())
    .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
  mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
  mvc.perform(get("/api/v1/cases")).andExpect(status().isUnauthorized());
 }
 @Test @org.springframework.security.test.context.support.WithMockUser(roles="VIEWER")
 void apiViewerCanReadButCannotWrite() throws Exception {
  mvc.perform(get("/api/v1/cases")).andExpect(status().isOk());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/cases")
   .contentType("application/json").content("{\"caseNumber\":\"DENIED\",\"title\":\"Test\",\"category\":\"Test\",\"status\":\"New\"}"))
   .andExpect(status().isForbidden());
 }
 @Test @org.springframework.security.test.context.support.WithMockUser(username="api-clerk",roles="CLERK")
 void apiValidatesInputsAndCreatesHistory() throws Exception {
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/cases").contentType("application/json").content("{}"))
   .andExpect(status().isBadRequest());
  var created=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/cases").contentType("application/json")
    .content("{\"caseNumber\":\"API-001\",\"title\":\"API test\",\"category\":\"Civil\",\"status\":\"New\"}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber()).andReturn();
  var match=java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(created.getResponse().getContentAsString());
  org.junit.jupiter.api.Assertions.assertTrue(match.find());
  mvc.perform(get("/api/v1/cases/"+match.group(1)+"/history")).andExpect(status().isOk()).andExpect(jsonPath("$[0].actor").value("api-clerk"));
  mvc.perform(get("/api/v1/cases/999999999")).andExpect(status().isNotFound());
 }

 @Test void jwtLoginGrantsReadAccessAndBadPasswordIsRejected() throws Exception {
  var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/login")
   .contentType("application/json").content("{\"email\":\"viewer@example.com\",\"password\":\"viewer\"}"))
   .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  String token=com.jayway.jsonpath.JsonPath.read(response,"$.token");
  mvc.perform(get("/api/v1/cases").header("Authorization","Bearer "+token)).andExpect(status().isOk());
  mvc.perform(get("/api/v1/cases").header("Authorization","Bearer invalid")).andExpect(status().isUnauthorized());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/login")
   .contentType("application/json").content("{\"email\":\"viewer@example.com\",\"password\":\"wrong\"}"))
   .andExpect(status().isUnauthorized());
 }

}
