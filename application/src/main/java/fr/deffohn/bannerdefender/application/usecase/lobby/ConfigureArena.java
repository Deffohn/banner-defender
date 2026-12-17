package fr.deffohn.bannerdefender.application.usecase.lobby;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

import java.util.function.Function;

public final class ConfigureArena {
    private final MatchRepository matches;

    public ConfigureArena(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult setLobbySpawn(LocationPos pos) {
        return edit(match -> match.setLobbySpawn(pos));
    }

    public MatchResult setDefenderSpawn(LocationPos pos) {
        return edit(match -> match.setDefenderSpawn(pos));
    }

    public MatchResult addAttackerListSpawn(LocationPos pos) {
        return edit(match -> match.addAttackerListSpawn(pos));
    }

    public MatchResult syncAttackerSpawnsFromConfig(fr.deffohn.bannerdefender.domain.spawn.AttackerSpawnRepartition repartition) {
        return edit(match -> match.syncAttackerSpawns(repartition));
    }

    public MatchResult setBanner(BlockPos bannerPos, BlockPos supportPos) {
        return edit(match -> match.setBanner(bannerPos, supportPos));
    }

    private MatchResult edit(Function<Match, MatchResult> action) {
        Match match = MatchLookup.require(matches);
        MatchResult result = action.apply(match);
        matches.save(match);
        return result;
    }
}
