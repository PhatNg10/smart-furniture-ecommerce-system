package com.smartfurniture.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Đội giao hàng và lắp đặt của cửa hàng. */
@Entity
@Table(name = "install_team")
@Getter
@Setter
@NoArgsConstructor
public class InstallTeam {

    @Id
    @Column(columnDefinition = "TINYINT")
    private Integer id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 15)
    private String phone;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
