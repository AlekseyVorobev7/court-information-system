package com.example.court.service;

import com.example.court.model.*;
import com.example.court.repository.*;
import com.example.court.exception.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

@Service @RequiredArgsConstructor
public class CaseWorkflowService {
 private final CourtCaseRepository cases;
 private final HearingRepository hearings;
 private final CaseEventRepository events;
 private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
 private CourtCase get(Long id){return cases.findById(id).orElseThrow(()->new EntityNotFoundException("Дело не найдено"));}
 private void event(CourtCase c,String title,String details){
  CaseEvent e=new CaseEvent(); e.setCourtCase(c);e.setOccurredAt(LocalDateTime.now());e.setTitle(title);e.setDetails(details);
  var auth=SecurityContextHolder.getContext().getAuthentication();e.setActor(auth==null?"Система":auth.getName());events.save(e);
 }
 @Transactional public CourtCase saveCase(CourtCase form){
  boolean fresh=form.getId()==null;
  CourtCase c=fresh?new CourtCase():get(form.getId());
  String oldStatus=c.getStatus();
  // Recheck future hearings if the judge is changed.
  if(!fresh&&!Objects.equals(c.getJudge(),form.getJudge())) for(Hearing h:hearings.findByCourtCaseIdOrderByStartsAtDesc(c.getId())) {
   if(h.getStartsAt().isAfter(LocalDateTime.now()))checkConflict(h.getId(),h.getStartsAt(),end(h),h.getRoom(),form.getJudge());
  }
  c.setCaseNumber(form.getCaseNumber().trim());c.setTitle(form.getTitle().trim());c.setCategory(form.getCategory().trim());
  c.setStatus(form.getStatus().trim());c.setJudge(form.getJudge());c.setReceivedAt(form.getReceivedAt());c.setDescription(form.getDescription());
  cases.saveAndFlush(c);
  if(fresh)event(c,"Дело зарегистрировано","Номер: "+c.getCaseNumber()+". Статус: "+c.getStatus());
  else if(!Objects.equals(oldStatus,c.getStatus()))event(c,"Изменён статус",oldStatus+" → "+c.getStatus());
  else event(c,"Обновлены сведения о деле","Изменена карточка дела");
  return c;
 }
 public static LocalDateTime end(Hearing h){return h.getEndsAt()==null?h.getStartsAt().plusHours(1):h.getEndsAt();}
 private void checkConflict(Long exclude,LocalDateTime start,LocalDateTime finish,String room,String judge){
  if(finish==null||!finish.isAfter(start))throw new IllegalArgumentException("Окончание заседания должно быть позже начала");
  for(Hearing other:hearings.findAll()){
   if(Objects.equals(exclude,other.getId()))continue;
   if(start.isBefore(end(other))&&finish.isAfter(other.getStartsAt())){
    boolean sameRoom=room!=null&&!room.isBlank()&&room.trim().equalsIgnoreCase(other.getRoom()==null?"":other.getRoom().trim());
    String otherJudge=other.getCourtCase().getJudge();
    boolean sameJudge=judge!=null&&!judge.isBlank()&&judge.trim().equalsIgnoreCase(otherJudge==null?"":otherJudge.trim());
    if(sameRoom||sameJudge)throw new IllegalArgumentException((sameRoom?"Зал уже занят":"У судьи уже назначено заседание")+" в это время: дело "+other.getCourtCase().getCaseNumber());
   }
  }
 }
 @Transactional public Hearing saveHearing(Long caseId,Long hearingId,LocalDateTime start,LocalDateTime finish,String room,String result,String transcript){
  CourtCase c=get(caseId);Hearing h=hearingId==null?new Hearing():hearing(caseId,hearingId);
  LocalDateTime effectiveEnd=finish==null?start.plusHours(1):finish;
  checkConflict(hearingId,start,effectiveEnd,room,c.getJudge());
  String previous=h.getStartsAt()==null?null:DATE.format(h.getStartsAt());
  boolean moved=previous!=null&&(!Objects.equals(h.getStartsAt(),start)||!Objects.equals(h.getRoom(),room)||!Objects.equals(end(h),effectiveEnd));
  h.setCourtCase(c);h.setStartsAt(start);h.setEndsAt(effectiveEnd);h.setRoom(room);h.setResult(result);h.setTranscript(transcript);hearings.save(h);
  event(c,previous==null?"Назначено заседание":moved?"Заседание перенесено":"Обновлены материалы заседания",
   (moved?"Ранее: "+previous+". ":"")+"Дата: "+DATE.format(start)+"–"+effectiveEnd.toLocalTime()+". Зал: "+(room==null?"не указан":room));
  return h;
 }
 public Hearing hearing(Long caseId,Long hearingId){Hearing h=hearings.findById(hearingId).orElseThrow(()->new EntityNotFoundException("Заседание не найдено"));if(!h.getCourtCase().getId().equals(caseId))throw new EntityNotFoundException("Заседание не относится к делу");return h;}
 @Transactional public void deleteHearing(Long caseId,Long hearingId){Hearing h=hearing(caseId,hearingId);event(h.getCourtCase(),"Заседание удалено","Дата: "+DATE.format(h.getStartsAt()));hearings.delete(h);}
}
