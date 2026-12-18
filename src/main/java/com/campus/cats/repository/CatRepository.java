package com.campus.cats.repository;

import com.campus.cats.entity.Cat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface CatRepository extends JpaRepository<Cat, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Cat c set c.popularity = coalesce(c.popularity, 0) + 1, c.updatedAt = CURRENT_TIMESTAMP where c.id = :id")
    int incrementLikes(@Param("id") Long id);

    // 根据名字查找猫咪
    Cat findByName(String name);

    // 根据颜色查找猫咪
    List<Cat> findByColor(String color);

    // 根据位置查找猫咪
    List<Cat> findByLocationName(String locationName);

    // 查找亲人的猫咪
    List<Cat> findByIsFriendly(Boolean isFriendly);

    // 按人气排序
    List<Cat> findAllByOrderByPopularityDesc();
}