package com.campus.cats.service;

import com.campus.cats.entity.Cat;
import com.campus.cats.repository.CatRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CatService {

    @Autowired
    private CatRepository catRepository;

    // 获取所有猫咪
    public List<Cat> getAllCats() {
        return catRepository.findAll();
    }

    // 根据ID获取猫咪
    public Optional<Cat> getCatById(Long id) {
        return catRepository.findById(id);
    }

    // 根据名字获取猫咪
    public Cat getCatByName(String name) {
        return catRepository.findByName(name);
    }

    // 根据颜色筛选猫咪
    public List<Cat> getCatsByColor(String color) {
        return catRepository.findByColor(color);
    }

    // 根据位置筛选猫咪
    public List<Cat> getCatsByLocation(String location) {
        return catRepository.findByLocationName(location);
    }

    // 获取亲人的猫咪
    public List<Cat> getFriendlyCats() {
        return catRepository.findByIsFriendly(true);
    }

    // 按人气排序
    public List<Cat> getCatsByPopularity() {
        return catRepository.findAllByOrderByPopularityDesc();
    }

    // 添加新猫咪
    public Cat addCat(Cat cat) {
        return catRepository.save(cat);
    }

    // 更新猫咪信息
    @Transactional
    public Cat updateCat(Long id, Cat catDetails) {
        Optional<Cat> catOptional = catRepository.findById(id);
        if (catOptional.isPresent()) {
            Cat cat = catOptional.get();
            cat.setName(catDetails.getName());
            cat.setColor(catDetails.getColor());
            cat.setDescription(catDetails.getDescription());
            cat.setImageUrl(catDetails.getImageUrl());
            // Profile editing preserves any existing map coordinates.
            cat.setLocationName(catDetails.getLocationName());
            cat.setIsFriendly(catDetails.getIsFriendly());
            return catRepository.save(cat);
        }
        return null;
    }

    // 删除猫咪
    public boolean deleteCat(Long id) {
        if (catRepository.existsById(id)) {
            catRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Atomic database increment prevents lost likes from simultaneous requests.
    @Transactional
    public boolean likeCat(Long id) {
        return catRepository.incrementLikes(id) > 0;
    }
}
