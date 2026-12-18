package com.campus.cats.controller;

import com.campus.cats.entity.Cat;
import com.campus.cats.service.CatService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/cats")
public class CatController {
    private final CatService service;
    public CatController(CatService service) { this.service = service; }

    @GetMapping
    public List<Cat> list() { return service.getAllCats(); }

    @GetMapping("/{id}")
    public Cat get(@PathVariable Long id) {
        return service.getCatById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "猫咪不存在"));
    }

    // Only profile fields are accepted; clients cannot overwrite IDs or likes.
    public record Profile(String name, String locationName, String description, String imageUrl,
                          String color, Boolean isFriendly) {}

    private Cat profile(Profile input) {
        if (input.name() == null || input.name().isBlank() || input.name().length() > 50
                || input.locationName() == null || input.locationName().isBlank() || input.locationName().length() > 100
                || input.description() != null && input.description().length() > 10000
                || input.color() != null && input.color().length() > 20
                || input.imageUrl() != null && (input.imageUrl().length() > 500
                    || !input.imageUrl().isBlank() && !input.imageUrl().matches("(?i)^(https?://|/(?!/)|images/|uploads/).*"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请检查名字、位置和图片地址格式或长度");
        }
        Cat cat = new Cat();
        cat.setName(input.name().trim());
        cat.setLocationName(input.locationName().trim());
        cat.setDescription(input.description());
        cat.setImageUrl(input.imageUrl() == null || input.imageUrl().isBlank() ? "/cat-placeholder.svg" : input.imageUrl());
        cat.setColor(input.color());
        cat.setIsFriendly(input.isFriendly() == null || input.isFriendly());
        return cat;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Cat create(@RequestBody Profile input) { return service.addCat(profile(input)); }

    @PutMapping("/{id}")
    public Cat update(@PathVariable Long id, @RequestBody Profile input) {
        Cat saved = service.updateCat(id, profile(input));
        if (saved == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "猫咪不存在");
        return saved;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!service.deleteCat(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "猫咪不存在");
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.campus.cats.service.DailyLikeService dailyLikes;

    @PostMapping("/{id}/like")
    public Cat like(@PathVariable Long id) {
        dailyLikes.like("CAT", id);
        return get(id);
    }
}
