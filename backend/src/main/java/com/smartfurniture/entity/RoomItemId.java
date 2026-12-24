package com.smartfurniture.entity;

import java.io.Serializable;

// Khóa ghép của RoomItem
public record RoomItemId(Integer room, Long product) implements Serializable {
}
