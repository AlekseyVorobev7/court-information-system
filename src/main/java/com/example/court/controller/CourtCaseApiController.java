package com.example.court.controller;

import com.example.court.model.*;
import com.example.court.repository.*;
import com.example.court.service.CaseWorkflowService;
import com.example.court.exception.EntityNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.util.*;

/** REST interface to the same workflow used by server-rendered pages. */
@RestController @RequestMapping("/api/v1/cases") @RequiredArgsConstructor
@SecurityRequirement(name="bearerAuth") @Tag(name="Дела и заседания")
public class CourtCaseApiController {
 private final CourtCaseRepository cases;
 private final HearingRepository hearings;
 private final CaseEventRepository events;
 private final CasePhotoRepository photos;
 private final CaseWorkflowService workflow;
 public record CaseInput(@NotBlank @Size(max=255) String caseNumber,@NotBlank @Size(max=255) String title,
  @NotBlank @Size(max=255) String category,@NotBlank @Size(max=255) String status,@Size(max=255) String judge,
  LocalDate receivedAt,@Size(max=4000) String description){}
 public record HearingInput(@NotNull LocalDateTime startsAt,LocalDateTime endsAt,@Size(max=255) String room,
  @Size(max=255) String result,String transcript){}
 public record HearingView(Long id,LocalDateTime startsAt,LocalDateTime endsAt,String room,String result,String transcript){}
 public record EventView(Long id,LocalDateTime occurredAt,String title,String details,String actor){}
 private CourtCase get(Long id){return cases.findById(id).orElseThrow(()->new EntityNotFoundException("Дело не найдено"));}
 private HearingView view(Hearing h){return new HearingView(h.getId(),h.getStartsAt(),CaseWorkflowService.end(h),h.getRoom(),h.getResult(),h.getTranscript());}
 @GetMapping @Operation(summary="Поиск и сортировка дел")
 public List<CourtCase> list(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="date") String sort){
  String field=switch(sort){case "number"->"caseNumber";case "title"->"title";case "status"->"status";default->"receivedAt";};
  return cases.findAll((root,query,cb)->{
   var text="%"+q.trim().toLowerCase(Locale.ROOT)+"%";
   var search=cb.or(cb.like(cb.lower(root.get("caseNumber")),text),cb.like(cb.lower(root.get("title")),text),cb.like(cb.lower(root.get("judge")),text));
   return cb.and(q.isBlank()?cb.conjunction():search,status.isBlank()?cb.conjunction():cb.equal(root.get("status"),status));
  },Sort.by(field));
 }
 @GetMapping("/{id}") @Operation(summary="Карточка дела") public CourtCase one(@PathVariable Long id){return get(id);}
 private CourtCase save(Long id,CaseInput input){CourtCase c=new CourtCase();c.setId(id);c.setCaseNumber(input.caseNumber());c.setTitle(input.title());c.setCategory(input.category());c.setStatus(input.status());c.setJudge(input.judge());c.setReceivedAt(input.receivedAt());c.setDescription(input.description());return workflow.saveCase(c);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 @Operation(summary="Зарегистрировать дело") public CourtCase create(@RequestBody @Valid CaseInput input){return save(null,input);}
 @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 @Operation(summary="Обновить дело с записью истории") public CourtCase update(@PathVariable Long id,@RequestBody @Valid CaseInput input){get(id);return save(id,input);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasAnyRole('ADMIN','CLERK')") @Transactional
 @Operation(summary="Удалить дело и связанные материалы") public void delete(@PathVariable Long id){get(id);events.deleteByCourtCaseId(id);hearings.deleteByCourtCaseId(id);photos.deleteByCourtCaseId(id);cases.deleteById(id);}
 @GetMapping("/{id}/hearings") @Operation(summary="Заседания дела") public List<HearingView> hearings(@PathVariable Long id){get(id);return hearings.findByCourtCaseIdOrderByStartsAtDesc(id).stream().map(this::view).toList();}
 @PostMapping("/{id}/hearings") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 @Operation(summary="Назначить заседание с проверкой конфликтов") public HearingView createHearing(@PathVariable Long id,@RequestBody @Valid HearingInput input){return view(workflow.saveHearing(id,null,input.startsAt(),input.endsAt(),input.room(),input.result(),input.transcript()));}
 @PutMapping("/{id}/hearings/{hearingId}") @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 @Operation(summary="Перенести или изменить заседание") public HearingView updateHearing(@PathVariable Long id,@PathVariable Long hearingId,@RequestBody @Valid HearingInput input){return view(workflow.saveHearing(id,hearingId,input.startsAt(),input.endsAt(),input.room(),input.result(),input.transcript()));}
 @DeleteMapping("/{id}/hearings/{hearingId}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
 public void deleteHearing(@PathVariable Long id,@PathVariable Long hearingId){workflow.deleteHearing(id,hearingId);}
 @GetMapping("/{id}/history") @Operation(summary="История движения дела") public List<EventView> history(@PathVariable Long id){get(id);return events.findByCourtCaseIdOrderByOccurredAtDescIdDesc(id).stream().map(e->new EventView(e.getId(),e.getOccurredAt(),e.getTitle(),e.getDetails(),e.getActor())).toList();}
}
