package com.smartfurniture.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Danh mục tỉnh, thành phố, dùng cho địa chỉ giao hàng. */
@Entity
@Table(name = "province")
@Getter
@Setter
@NoArgsConstructor
public class Province {

    @Id
    @Column(length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;
}
