package com.concert.msa.project.domain.user.entity;

import com.concert.msa.project.global.enums.Gender;
import com.concert.msa.project.global.enums.UserRole;
import com.concert.msa.project.global.enums.UserStatus;
import com.concert.msa.project.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "users")
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, unique = true, length = 100)
    String email;

    @Column(nullable = false, length = 255)
    String password;

    @Column(nullable = false, length = 50)
    String name;

    @Column(length = 10)
    @Enumerated(EnumType.STRING)
    Gender gender;

    @Column
    LocalDate birthDate;

    @Column(length = 20)
    String phone;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    UserRole role;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    UserStatus status;

    @Builder
    public User(String email, String password, String name, Gender gender,
            LocalDate birthDate, String phone, UserRole role, UserStatus status) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.gender = gender;
        this.birthDate = birthDate;
        this.phone = phone;
        this.role = role;
        this.status = status;
    }
}
