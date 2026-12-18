package com.campus.cats.repository;

import com.campus.cats.entity.CatPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CatPhotoRepository extends JpaRepository<CatPhoto, Long> {

    // 根据猫咪ID查找照片
    List<CatPhoto> findByCatId(Long catId);

    // 按点赞数排序
    List<CatPhoto> findAllByOrderByLikesDesc();

    // 按时间排序（最新的在前）
    List<CatPhoto> findAllByOrderByCreatedAtDesc();
}