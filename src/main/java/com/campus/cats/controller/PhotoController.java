package com.campus.cats.controller;

import com.campus.cats.entity.CatPhoto;
import com.campus.cats.service.CatPhotoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/photos")
public class PhotoController {

    @Autowired
    private CatPhotoService photoService;

    // 获取所有照片
    @GetMapping
    public ResponseEntity<List<CatPhoto>> getAllPhotos() {
        return ResponseEntity.ok(photoService.getAllPhotos());
    }

    // 根据猫咪ID获取照片
    @GetMapping("/cat/{catId}")
    public ResponseEntity<List<CatPhoto>> getPhotosByCat(@PathVariable Long catId) {
        return ResponseEntity.ok(photoService.getPhotosByCatId(catId));
    }

    // 获取热门照片
    @GetMapping("/popular")
    public ResponseEntity<List<CatPhoto>> getPopularPhotos() {
        return ResponseEntity.ok(photoService.getPopularPhotos());
    }

    // 上传照片
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadPhoto(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "catId", required = false) Long catId,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "uploaderName", required = false) String uploaderName) {

        Map<String, Object> response = new HashMap<>();

        try {
            // 验证文件
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "请选择文件");
                return ResponseEntity.badRequest().body(response);
            }

            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                response.put("success", false);
                response.put("message", "只能上传图片文件");
                return ResponseEntity.badRequest().body(response);
            }

            // 上传照片
            CatPhoto photo = photoService.uploadPhoto(file, catId, description, uploaderName);

            response.put("success", true);
            response.put("message", "上传成功");
            response.put("photo", photo);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "上传失败：" + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @Autowired
    private com.campus.cats.service.DailyLikeService dailyLikes;
    @PostMapping("/{photoId}/like")
    public ResponseEntity<Map<String,Object>> likePhoto(@PathVariable Long photoId){
        int likes=dailyLikes.like("PHOTO",photoId);
        return ResponseEntity.ok(Map.of("success",true,"likes",likes));
    }

    // 删除照片
    @DeleteMapping("/{photoId}")
    public ResponseEntity<Map<String, Object>> deletePhoto(@PathVariable Long photoId) {
        Map<String, Object> response = new HashMap<>();
        boolean deleted = photoService.deletePhoto(photoId);
        if (deleted) {
            response.put("success", true);
            response.put("message", "删除成功");
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "照片不存在");
            return ResponseEntity.status(404).body(response);
        }
    }
}