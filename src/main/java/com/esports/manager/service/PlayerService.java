package com.esports.manager.service;

import com.esports.manager.model.Player;
import com.esports.manager.repository.Repository;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

public class PlayerService {
    private final Repository<Player> playerRepo;
    private final ActivityService activityService;

    public PlayerService(Repository<Player> playerRepo, ActivityService activityService) {
        this.playerRepo = playerRepo;
        this.activityService = activityService;
    }

    public ObservableList<Player> getAll() {
        return playerRepo.findAll();
    }

    public Player save(Player player, boolean isNew) {
        if (player.isCaptain() && player.getTeamId() != null && !player.getTeamId().isBlank()) {
            for (Player teammate : new ArrayList<>(playerRepo.findAll())) {
                if (!teammate.getId().equals(player.getId())
                        && player.getTeamId().equals(teammate.getTeamId())
                        && teammate.isCaptain()) {
                    teammate.setCaptain(false);
                    playerRepo.save(teammate);
                }
            }
        }
        playerRepo.save(player);
        activityService.log("PLAYER", (isNew ? "Thêm tuyển thủ: " : "Cập nhật tuyển thủ: ") + player.getInGameName());
        return player;
    }

    /** Resolve duplicate captain flags left by older data when the application starts. */
    public void normalizeCaptains() {
        Set<String> teamsWithCaptain = new HashSet<>();
        var orderedPlayers = new ArrayList<>(playerRepo.findAll());
        orderedPlayers.sort(Comparator
                .comparing(Player::getTeamId, Comparator.nullsLast(String::compareTo))
                .thenComparing(Player::getId, Comparator.nullsLast(String::compareTo)));

        for (Player player : orderedPlayers) {
            String teamId = player.getTeamId();
            if (!player.isCaptain() || teamId == null || teamId.isBlank()) continue;
            if (!teamsWithCaptain.add(teamId)) {
                player.setCaptain(false);
                playerRepo.save(player);
            }
        }
    }

    public boolean delete(String id) {
        return playerRepo.findById(id).map(p -> {
            playerRepo.deleteById(id);
            activityService.log("PLAYER", "Đã xóa tuyển thủ: " + p.getInGameName());
            return true;
        }).orElse(false);
    }
}
