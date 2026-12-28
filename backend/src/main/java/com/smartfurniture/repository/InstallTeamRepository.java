package com.smartfurniture.repository;

import com.smartfurniture.entity.InstallTeam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Đọc ghi đội lắp đặt. */
public interface InstallTeamRepository extends JpaRepository<InstallTeam, Integer> {

    List<InstallTeam> findByActiveTrueOrderById();
}
