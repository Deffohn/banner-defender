package fr.deffohn.bannerdefender.paper.listener;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.paper.bridge.Locations;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

public final class ArenaProtectionListener implements Listener {
    private final MatchRepository matches;

    public ArenaProtectionListener(MatchRepository matches) {
        this.matches = matches;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSupportBreak(BlockBreakEvent event) {
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        BlockPos broken = Locations.fromBlock(event.getBlock());
        if (match.isProtectedObjectiveBlock(broken)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        filterExplosion(event.blockList(), event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        filterExplosion(event.blockList(), event);
    }

    private void filterExplosion(java.util.List<Block> blocks, Object source) {
        Match match = matches.load().orElse(null);
        if (match == null || !match.bannerProtectionActive()) {
            return;
        }
        blocks.removeIf(block -> stripFromExplosion(match, Locations.fromBlock(block)));
    }

    private static boolean stripFromExplosion(Match match, BlockPos pos) {
        if (match.arena().bannerPosition().map(banner -> banner.sameBlock(pos)).orElse(false)) {
            return true;
        }
        return match.isProtectedObjectiveBlock(pos);
    }
}