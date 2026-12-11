package com.example.court.web;

import com.example.court.model.Hearing;
import com.example.court.repository.HearingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller @RequiredArgsConstructor
public class CalendarController {
 private final HearingRepository hearings;
 public record Day(LocalDate date, boolean currentMonth, boolean today, List<Hearing> hearings) {}
 @GetMapping("/calendar") @Transactional(readOnly=true)
 public String calendar(@RequestParam(required=false) String month,@RequestParam(defaultValue="") String judge,@RequestParam(defaultValue="") String room,Model model){
  YearMonth selected;
  try{selected=month==null||month.isBlank()?YearMonth.now():YearMonth.parse(month);if(selected.getYear()<1900||selected.getYear()>2100)throw new IllegalArgumentException();}
  catch(Exception e){throw new IllegalArgumentException("Укажите месяц в формате ГГГГ-ММ (1900–2100)");}
  LocalDate first=selected.atDay(1);LocalDate gridStart=first.minusDays(first.getDayOfWeek().getValue()-1);
  LocalDate last=selected.atEndOfMonth();LocalDate gridEnd=last.plusDays(7-last.getDayOfWeek().getValue());
  var all=hearings.findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAtAsc(gridStart.atStartOfDay(),gridEnd.plusDays(1).atStartOfDay());
  var filtered=all.stream().filter(h->judge.isBlank()||(h.getCourtCase().getJudge()!=null&&h.getCourtCase().getJudge().toLowerCase(Locale.ROOT).contains(judge.toLowerCase(Locale.ROOT))))
   .filter(h->room.isBlank()||(h.getRoom()!=null&&h.getRoom().equalsIgnoreCase(room.trim()))).toList();
  List<Day> days=new ArrayList<>();
  for(LocalDate date=gridStart;!date.isAfter(gridEnd);date=date.plusDays(1)){
   final LocalDate day=date;days.add(new Day(day,YearMonth.from(day).equals(selected),day.equals(LocalDate.now()),filtered.stream().filter(h->h.getStartsAt().toLocalDate().equals(day)).toList()));
  }
  model.addAttribute("days",days);model.addAttribute("month",selected.toString());
  model.addAttribute("monthLabel",first.format(DateTimeFormatter.ofPattern("LLLL yyyy",Locale.forLanguageTag("ru"))));
  model.addAttribute("previousMonth",selected.minusMonths(1).toString());model.addAttribute("nextMonth",selected.plusMonths(1).toString());
  model.addAttribute("judge",judge);model.addAttribute("room",room);model.addAttribute("total",filtered.stream().filter(h->YearMonth.from(h.getStartsAt()).equals(selected)).count());
  return "calendar";
 }
}
