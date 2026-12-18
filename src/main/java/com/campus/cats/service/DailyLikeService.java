package com.campus.cats.service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
@Service
public class DailyLikeService {
 private final JdbcTemplate jdbc;
 public DailyLikeService(JdbcTemplate jdbc){this.jdbc=jdbc;}
 @Transactional
 public int like(String type,Long id){
  String table=switch(type){case "CAT" -> "cats";case "PHOTO" -> "cat_photos";default -> throw new IllegalArgumentException();};
  String column=type.equals("CAT")?"popularity":"likes";
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser"))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  // Lock the target for consistent totals and to serialize simultaneous likes.
  var rows=jdbc.queryForList("SELECT id FROM "+table+" WHERE id=? FOR UPDATE",id);
  if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  LocalDate day=LocalDate.now(ZoneId.of("Asia/Shanghai"));
  int inserted=jdbc.update("INSERT IGNORE INTO daily_likes(username,target_type,target_id,like_day) VALUES(?,?,?,?)",auth.getName(),type,id,day);
  if(inserted==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"今天已经点过赞啦，明天再来吧");
  jdbc.update("UPDATE "+table+" SET "+column+"=COALESCE("+column+",0)+1 WHERE id=?",id);
  return jdbc.queryForObject("SELECT "+column+" FROM "+table+" WHERE id=?",Integer.class,id);
 }
}
