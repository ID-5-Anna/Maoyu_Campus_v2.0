package com.campus.cats;
import com.campus.cats.service.DailyLikeService;
import com.campus.cats.repository.CatPhotoRepository;
import com.campus.cats.entity.CatPhoto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class DailyLikeTests {
 @Autowired DailyLikeService service;
 @Autowired CatPhotoRepository photos;
 @Test @WithMockUser(username="daily-like-test")
 void repeatedLikeDoesNotIncreaseCount(){
  var photo=photos.saveAndFlush(new CatPhoto(null,"/test.jpg","test"));
  assertEquals(1,service.like("PHOTO",photo.getId()));
  var error=assertThrows(ResponseStatusException.class,()->service.like("PHOTO",photo.getId()));
  assertEquals(409,error.getStatusCode().value());
 }
}
