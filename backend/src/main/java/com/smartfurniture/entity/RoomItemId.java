package com.smartfurniture.entity;

import java.io.Serializable;

/** Khóa chính của RoomItem, gồm phòng và sản phẩm. */
public record RoomItemId(Integer room, Long product) implements Serializable {
}
