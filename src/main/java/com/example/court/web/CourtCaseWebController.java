package com.example.court.web;

import com.example.court.model.*;
import com.example.court.repository.*;
import com.example.court.exception.EntityNotFoundException;
import com.example.court.export.CaseExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.persistence.criteria.Predicate;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Controller @RequiredArgsConstructor @RequestMapping("/cases")
public class CourtCaseWebController {
 private final CourtCaseRepository cases;
 private final HearingRepository hearings;
 private final CasePhotoRepository photos;
 private final UserRepository users;
 private final CaseExportService exporter;
 private final com.example.court.service.CaseWorkflowService workflow;
 private final CaseEventRepository events;
 private CourtCase get(Long id){return cases.findById(id).orElseThrow(()->new EntityNotFoundException("Дело не найдено"));}
 private List<CourtCase> search(String q,String status,String sort){
  String key=switch(sort==null?"":sort){case "number"->"caseNumber";case "title"->"title";case "status"->"status";default->"receivedAt";};
  Specification<CourtCase> filter=(root,query,cb)->{
   List<Predicate> predicates=new ArrayList<>();
   if(q!=null&&!q.isBlank()){String v="%"+q.trim().toLowerCase()+"%";predicates.add(cb.or(cb.like(cb.lower(root.get("caseNumber")),v),cb.like(cb.lower(root.get("title")),v),cb.like(cb.lower(root.get("judge")),v)));}
   if(status!=null&&!status.isBlank())predicates.add(cb.equal(root.get("status"),status));
   return cb.and(predicates.toArray(new Predicate[0]));
  };
  return cases.findAll(filter,Sort.by(key.equals("receivedAt")?Sort.Direction.DESC:Sort.Direction.ASC,key));
 }
 @GetMapping public String list(@RequestParam(required=false) String q,@RequestParam(required=false) String status,@RequestParam(required=false) String sort,Model model){
  model.addAttribute("cases",search(q,status,sort));model.addAttribute("q",q);model.addAttribute("status",status);model.addAttribute("sort",sort);return "cases/list";
 }
 @GetMapping("/{id}") public String detail(@PathVariable Long id,Model model){model.addAttribute("courtCase",get(id));model.addAttribute("hearings",hearings.findByCourtCaseIdOrderByStartsAtDesc(id));model.addAttribute("photos",photos.findByCourtCaseId(id));model.addAttribute("events",events.findByCourtCaseIdOrderByOccurredAtDescIdDesc(id));return "cases/detail";}
 @GetMapping("/new") @PreAuthorize("hasAnyRole('ADMIN','CLERK')") public String create(Model model){model.addAttribute("courtCase",new CourtCase());return "cases/form";}
 @GetMapping("/{id}/edit") @PreAuthorize("hasAnyRole('ADMIN','CLERK')") public String edit(@PathVariable Long id,Model model){model.addAttribute("courtCase",get(id));return "cases/form";}
 @PostMapping @PreAuthorize("hasAnyRole('ADMIN','CLERK')") public String save(@ModelAttribute CourtCase form,Model model,RedirectAttributes redirect){
  if(form.getCaseNumber()==null||form.getCaseNumber().isBlank()||form.getTitle()==null||form.getTitle().isBlank()||form.getCategory()==null||form.getCategory().isBlank()||form.getStatus()==null||form.getStatus().isBlank()){
   model.addAttribute("courtCase",form);model.addAttribute("error","Заполните номер, название, категорию и статус");return "cases/form";
  }
  if(form.getId()!=null && !cases.existsById(form.getId()))throw new EntityNotFoundException("Дело не найдено");
  try {CourtCase saved=workflow.saveCase(form);redirect.addFlashAttribute("success","Дело сохранено");return "redirect:/cases/"+saved.getId();}
  catch(IllegalArgumentException e){model.addAttribute("courtCase",form);model.addAttribute("error",e.getMessage());return "cases/form";}
  catch(org.springframework.dao.DataIntegrityViolationException e){model.addAttribute("courtCase",form);model.addAttribute("error","Дело с таким номером уже существует");return "cases/form";}
 }
 @PostMapping("/{id}/delete") @PreAuthorize("hasAnyRole('ADMIN','CLERK')") @Transactional public String delete(@PathVariable Long id,RedirectAttributes redirect){get(id);events.deleteByCourtCaseId(id);hearings.deleteByCourtCaseId(id);photos.deleteByCourtCaseId(id);cases.deleteById(id);redirect.addFlashAttribute("success","Дело удалено");return "redirect:/cases";}
 @PostMapping("/{id}/hearings") @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 public String addHearing(@PathVariable Long id,
 @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
 @RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) LocalDateTime endsAt,
 @RequestParam(required=false) String room,@RequestParam(required=false) String result,@RequestParam(required=false) String transcript,RedirectAttributes redirect){
  try{workflow.saveHearing(id,null,startsAt,endsAt,room,result,transcript);redirect.addFlashAttribute("success","Заседание назначено");}
  catch(IllegalArgumentException e){redirect.addFlashAttribute("error",e.getMessage());}
  return "redirect:/cases/"+id;
 }
 @GetMapping("/{id}/hearings/{hearingId}/edit") @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 public String editHearingForm(@PathVariable Long id,@PathVariable Long hearingId,Model model){
  Hearing h=hearingForCase(id,hearingId);
  model.addAttribute("hearing",h);model.addAttribute("caseId",id);return "cases/hearing-form";
 }
 @PostMapping("/{id}/hearings/{hearingId}/edit") @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 public String editHearing(@PathVariable Long id,@PathVariable Long hearingId,
  @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
  @RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) LocalDateTime endsAt,
  @RequestParam(required=false) String room,@RequestParam(required=false) String result,@RequestParam(required=false) String transcript,Model model){
  try{workflow.saveHearing(id,hearingId,startsAt,endsAt,room,result,transcript);}
  catch(IllegalArgumentException e){
   Hearing draft=new Hearing();draft.setId(hearingId);draft.setStartsAt(startsAt);draft.setEndsAt(endsAt);draft.setRoom(room);draft.setResult(result);draft.setTranscript(transcript);
   model.addAttribute("hearing",draft);model.addAttribute("caseId",id);model.addAttribute("error",e.getMessage());return "cases/hearing-form";
  }
  return "redirect:/cases/"+id;
 }
 private Hearing hearingForCase(Long id,Long hearingId){
  Hearing h=hearings.findById(hearingId).orElseThrow(()->new EntityNotFoundException("Заседание не найдено"));
  if(!h.getCourtCase().getId().equals(id))throw new EntityNotFoundException("Заседание не относится к делу");
  return h;
 }
 @PostMapping("/{id}/hearings/{hearingId}/delete") @PreAuthorize("hasAnyRole('ADMIN','CLERK')") public String deleteHearing(@PathVariable Long id,@PathVariable Long hearingId){workflow.deleteHearing(id,hearingId);return "redirect:/cases/"+id;}

 @PostMapping("/{id}/photos") @PreAuthorize("hasAnyRole('ADMIN','CLERK')") public String upload(@PathVariable Long id,@RequestParam MultipartFile file,@RequestParam(required=false) String description,RedirectAttributes redirect) throws IOException{
  if(file.isEmpty()||file.getContentType()==null||!java.util.Set.of("image/jpeg","image/png","image/gif","image/webp").contains(file.getContentType())){redirect.addFlashAttribute("error","Выберите файл изображения");return "redirect:/cases/"+id;}
  CasePhoto photo=new CasePhoto();photo.setCourtCase(get(id));photo.setFileName(file.getOriginalFilename());photo.setContentType(file.getContentType());photo.setContent(file.getBytes());photo.setDescription(description);photos.save(photo);return "redirect:/cases/"+id;
 }
 @GetMapping("/{id}/photos/{photoId}") public ResponseEntity<byte[]> image(@PathVariable Long id,@PathVariable Long photoId){CasePhoto p=photos.findById(photoId).orElseThrow(()->new EntityNotFoundException("Фото не найдено"));if(!p.getCourtCase().getId().equals(id))throw new EntityNotFoundException("Фото не относится к делу");return ResponseEntity.ok().contentType(MediaType.parseMediaType(p.getContentType())).header(HttpHeaders.CONTENT_DISPOSITION,"inline").body(p.getContent());}
 @PostMapping("/{id}/photos/{photoId}/delete") @PreAuthorize("hasAnyRole('ADMIN','CLERK')") public String deletePhoto(@PathVariable Long id,@PathVariable Long photoId){CasePhoto p=photos.findById(photoId).orElseThrow(()->new EntityNotFoundException("Фото не найдено"));if(!p.getCourtCase().getId().equals(id))throw new EntityNotFoundException("Фото не относится к делу");photos.delete(p);return "redirect:/cases/"+id;}
 @GetMapping(value="/export.csv") @ResponseBody public ResponseEntity<byte[]> csv(@RequestParam(required=false) String q,@RequestParam(required=false) String status,@RequestParam(required=false) String sort){StringBuilder s=new StringBuilder("Номер;Название;Категория;Статус;Судья;Дата поступления\n");for(CourtCase c:search(q,status,sort))s.append(csvCell(c.getCaseNumber())).append(';').append(csvCell(c.getTitle())).append(';').append(csvCell(c.getCategory())).append(';').append(csvCell(c.getStatus())).append(';').append(csvCell(c.getJudge())).append(';').append(csvCell(c.getReceivedAt()==null?"":c.getReceivedAt().toString())).append('\n');return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=cases.csv").contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(("\uFEFF"+s).getBytes(StandardCharsets.UTF_8));}
 private String csvCell(String value){String v=value==null?"":value;if(v.startsWith("=")||v.startsWith("+")||v.startsWith("-")||v.startsWith("@"))v="'"+v;return "\""+v.replace("\"","\"\"")+"\"";}
 @GetMapping("/export.json") @ResponseBody public List<CourtCase> json(@RequestParam(required=false) String q,@RequestParam(required=false) String status,@RequestParam(required=false) String sort){return search(q,status,sort);}
 @GetMapping("/statistics") public String statistics(Model model){
  model.addAttribute("total",cases.count());model.addAttribute("usersTotal",users.count());
  model.addAttribute("hearingsTotal",hearings.count());model.addAttribute("photosTotal",photos.count());
  java.util.Map<Long,java.time.LocalDate> first=new java.util.HashMap<>();
  for(Hearing h:hearings.findAll()) first.merge(h.getCourtCase().getId(),h.getStartsAt().toLocalDate(),(a,b)->a.isBefore(b)?a:b);
  java.util.List<Long> days=new java.util.ArrayList<>();
  for(CourtCase c:cases.findAll()) if(c.getReceivedAt()!=null && first.containsKey(c.getId())) {
   long d=java.time.temporal.ChronoUnit.DAYS.between(c.getReceivedAt(),first.get(c.getId()));
   if(d>=0) days.add(d);
  }
  model.addAttribute("averageWaitDays",days.isEmpty()?"Нет данных":String.format(java.util.Locale.forLanguageTag("ru"),"%.1f дня",days.stream().mapToLong(Long::longValue).average().orElse(0)));
  return "cases/statistics";
 }

 @GetMapping("/{id}/export.json") @ResponseBody public java.util.Map<String,Object> caseJson(@PathVariable Long id){
  CourtCase c=get(id);
  return java.util.Map.of("case",c,"hearings",hearings.findByCourtCaseIdOrderByStartsAtDesc(id).stream().map(h->java.util.Map.of("date",h.getStartsAt().toString(),"room",h.getRoom()==null?"":h.getRoom(),"result",h.getResult()==null?"":h.getResult(),"transcript",h.getTranscript()==null?"":h.getTranscript())).toList(),"photos",photos.findByCourtCaseId(id).stream().map(p->java.util.Map.of("id",p.getId(),"fileName",p.getFileName(),"description",p.getDescription()==null?"":p.getDescription())).toList());
 }

 @GetMapping("/{id}/export.docx") @ResponseBody public ResponseEntity<byte[]> docx(@PathVariable Long id) throws IOException {
  byte[] data=exporter.docx(get(id),hearings.findByCourtCaseIdOrderByStartsAtDesc(id),photos.findByCourtCaseId(id));
  return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=case-"+id+".docx").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")).body(data);
 }
 @GetMapping("/{id}/export.pdf") @ResponseBody public ResponseEntity<byte[]> pdf(@PathVariable Long id) throws IOException {
  byte[] data=exporter.pdf(get(id),hearings.findByCourtCaseIdOrderByStartsAtDesc(id),photos.findByCourtCaseId(id));
  return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=case-"+id+".pdf").contentType(MediaType.APPLICATION_PDF).body(data);
 }

 @GetMapping("/{id}/export.zip") @ResponseBody public ResponseEntity<byte[]> archive(@PathVariable Long id) throws IOException {
  byte[] data=exporter.archive(get(id),hearings.findByCourtCaseIdOrderByStartsAtDesc(id),photos.findByCourtCaseId(id));
  return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=case-"+id+".zip").contentType(MediaType.parseMediaType("application/zip")).body(data);
 }

}
