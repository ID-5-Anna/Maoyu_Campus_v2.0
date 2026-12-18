package com.campus.cats.config;

import com.campus.cats.entity.Cat;
import com.campus.cats.repository.CatRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
public class CatDataInitializer implements CommandLineRunner {
    private final CatRepository repository;
    public CatDataInitializer(CatRepository repository) { this.repository = repository; }
    @Override
    @Transactional
    public void run(String... args) {
        if (repository.count() != 0) return;
        repository.saveAll(List.of(
            cat("陈皮", "橘白", "中北校区", "橘白相间的小猫，喜欢坐在自行车座上晒太阳，是校园里的“车座管理员”。", "/art/cats/chenpi.webp", true),
            cat("楚楚", "狸花", "中北校区", "狸花纹的小猫，常在落叶和灌木间安静地观察四周，眼神很认真。", "/art/cats/chuchu.webp", true),
            cat("幕布", "奶牛", "中北校区", "黑白相间的奶牛猫，喜欢在路边舒展身体，神情淡定又可爱。", "/art/cats/mubu.webp", true),
            cat("生气", "橘猫", "中北校区", "橘色虎斑猫，天生一张“生气”脸，其实只是安静地蹲在树下思考猫生。", "/art/cats/shengqi.webp", true),
            cat("桃酥", "橘白", "中北校区", "橘白相间的小猫，眼睛圆圆，对镜头充满好奇，像一块刚出炉的桃酥。", "/art/cats/taosu.webp", true)
        ));
    }
    private Cat cat(String name, String color, String location, String description, String imageUrl, boolean friendly) {
        Cat cat = new Cat(name, color, description);
        cat.setLocationName(location);
        cat.setIsFriendly(friendly);
        cat.setImageUrl(imageUrl);
        return cat;
    }
}
