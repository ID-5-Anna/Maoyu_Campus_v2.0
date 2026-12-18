package com.campus.cats;

import com.campus.cats.controller.CatController;
import com.campus.cats.entity.Cat;
import com.campus.cats.repository.CatRepository;
import com.campus.cats.service.CatService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CatPersistenceTests {
    @Autowired CatService service;
    @Autowired CatRepository repository;
    @Autowired CatController controller;
    @Autowired EntityManager entityManager;

    @Test
    void profileAndLikesSurviveDatabaseReloadAndEdit() {
        Cat saved = controller.create(new CatController.Profile("持久化测试猫", "测试位置", "数据库介绍", "/cat-placeholder.svg", "橘猫", true));
        Long id = saved.getId();
        assertNotNull(id);
        assertTrue(service.likeCat(id));
        assertTrue(service.likeCat(id));
        entityManager.flush();
        entityManager.clear();
        Cat loaded = repository.findById(id).orElseThrow();
        assertEquals("持久化测试猫", loaded.getName());
        assertEquals("测试位置", loaded.getLocationName());
        assertEquals("数据库介绍", loaded.getDescription());
        assertEquals("/cat-placeholder.svg", loaded.getImageUrl());
        assertEquals(2, loaded.getPopularity());
        controller.update(id, new CatController.Profile("更新后的猫", "新位置", "新介绍", "https://example.com/cat.jpg", "白猫", false));
        entityManager.flush();
        entityManager.clear();
        loaded = repository.findById(id).orElseThrow();
        assertEquals("更新后的猫", loaded.getName());
        assertEquals("新位置", loaded.getLocationName());
        assertEquals("https://example.com/cat.jpg", loaded.getImageUrl());
        assertEquals(2, loaded.getPopularity());
    }

    @Test
    void invalidProfilesAndMissingCatsAreRejected() {
        long before = repository.count();
        assertThrows(ResponseStatusException.class, () -> controller.create(new CatController.Profile(" ", "位置", "", "", "", true)));
        assertThrows(ResponseStatusException.class, () -> controller.create(new CatController.Profile("猫", "位置", "", "javascript:alert(1)", "", true)));
        assertThrows(ResponseStatusException.class, () -> controller.like(Long.MAX_VALUE));
        assertEquals(before, repository.count());
    }
}
