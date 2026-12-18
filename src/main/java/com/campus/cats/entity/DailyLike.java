package com.campus.cats.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity
@Table(name="daily_likes", uniqueConstraints=@UniqueConstraint(columnNames={"username","target_type","target_id","like_day"}))
public class DailyLike {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=32) private String username;
 @Column(name="target_type",nullable=false,length=8) private String targetType;
 @Column(name="target_id",nullable=false) private Long targetId;
 @Column(name="like_day",nullable=false) private LocalDate likeDay;
}
