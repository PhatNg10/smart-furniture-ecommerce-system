package com.smartfurniture.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/** Một phòng trong gói căn hộ, ví dụ phòng khách, kèm kích thước phòng. */
@Entity
@Table(name = "package_room")
@Getter
@Setter
@NoArgsConstructor
public class PackageRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_id", nullable = false)
    private ApartmentPackage apartmentPackage;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false)
    private Integer lengthCm;

    @Column(nullable = false)
    private Integer widthCm;

    @Column(nullable = false)
    private Integer heightCm;

    // Để trống thì trang xếp phòng tự sắp
    @JdbcTypeCode(SqlTypes.JSON)
    private List<RoomPlacement> layout;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RoomItem> items = new ArrayList<>();
}
