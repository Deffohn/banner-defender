package fr.deffohn.bannerdefender.application.service;

import fr.deffohn.bannerdefender.application.usecase.combat.HandleBannerBreak;
import fr.deffohn.bannerdefender.application.usecase.combat.HandlePlayerDeath;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.BootstrapMatch;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.ForceMatchVictory;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.PauseMatch;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.StartMatchCountdown;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.StopMatch;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.TickMatch;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.UnpauseMatch;
import fr.deffohn.bannerdefender.application.usecase.lobby.ConfigureArena;
import fr.deffohn.bannerdefender.application.usecase.lobby.CreateOrResetMatch;
import fr.deffohn.bannerdefender.application.usecase.lobby.JoinTeam;
import fr.deffohn.bannerdefender.application.usecase.lobby.LeaveTeam;
import fr.deffohn.bannerdefender.application.usecase.persistence.FinalizeMatchPersistence;
import fr.deffohn.bannerdefender.application.usecase.persistence.RecoverPersistedMatch;
import fr.deffohn.bannerdefender.application.usecase.presence.HandlePlayerConnect;
import fr.deffohn.bannerdefender.application.usecase.presence.HandlePlayerDisconnect;
import fr.deffohn.bannerdefender.application.usecase.query.GetMatchStatus;
import fr.deffohn.bannerdefender.application.usecase.world.SynchronizeDayTime;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.domain.port.TimeProvider;

public final class ApplicationServices {
    private final CreateOrResetMatch createOrReset;
    private final JoinTeam joinTeam;
    private final LeaveTeam leaveTeam;
    private final StartMatchCountdown startMatchCountdown;
    private final TickMatch tickMatch;
    private final HandlePlayerDeath handlePlayerDeath;
    private final HandleBannerBreak handleBannerBreak;
    private final HandlePlayerConnect handlePlayerConnect;
    private final HandlePlayerDisconnect handlePlayerDisconnect;
    private final StopMatch stopMatch;
    private final ConfigureArena configureArena;
    private final GetMatchStatus getMatchStatus;
    private final RecoverPersistedMatch recoverPersistedMatch;
    private final FinalizeMatchPersistence finalizeMatchPersistence;
    private final ForceMatchVictory forceMatchVictory;
    private final BootstrapMatch bootstrapMatch;
    private final SynchronizeDayTime synchronizeDayTime;
    private final PauseMatch pauseMatch;
    private final UnpauseMatch unpauseMatch;

    public ApplicationServices(MatchRepository matches, TimeProvider time) {
        this.createOrReset = new CreateOrResetMatch(matches, time);
        this.joinTeam = new JoinTeam(matches);
        this.leaveTeam = new LeaveTeam(matches);
        this.startMatchCountdown = new StartMatchCountdown(matches);
        this.tickMatch = new TickMatch(matches);
        this.handlePlayerDeath = new HandlePlayerDeath(matches);
        this.handleBannerBreak = new HandleBannerBreak(matches);
        this.handlePlayerConnect = new HandlePlayerConnect(matches);
        this.handlePlayerDisconnect = new HandlePlayerDisconnect(matches);
        this.stopMatch = new StopMatch(matches);
        this.configureArena = new ConfigureArena(matches);
        this.getMatchStatus = new GetMatchStatus(matches);
        this.recoverPersistedMatch = new RecoverPersistedMatch(matches);
        this.finalizeMatchPersistence = new FinalizeMatchPersistence(matches);
        this.forceMatchVictory = new ForceMatchVictory(matches);
        this.bootstrapMatch = new BootstrapMatch(createOrReset, recoverPersistedMatch, matches);
        this.synchronizeDayTime = new SynchronizeDayTime(matches);
        this.pauseMatch = new PauseMatch(matches);
        this.unpauseMatch = new UnpauseMatch(matches);
    }

    public CreateOrResetMatch createOrReset() {
        return createOrReset;
    }

    public JoinTeam joinTeam() {
        return joinTeam;
    }

    public LeaveTeam leaveTeam() {
        return leaveTeam;
    }

    public StartMatchCountdown startMatchCountdown() {
        return startMatchCountdown;
    }

    public TickMatch tickMatch() {
        return tickMatch;
    }

    public HandlePlayerDeath handlePlayerDeath() {
        return handlePlayerDeath;
    }

    public HandleBannerBreak handleBannerBreak() {
        return handleBannerBreak;
    }

    public HandlePlayerConnect handlePlayerConnect() {
        return handlePlayerConnect;
    }

    public HandlePlayerDisconnect handlePlayerDisconnect() {
        return handlePlayerDisconnect;
    }

    public StopMatch stopMatch() {
        return stopMatch;
    }

    public ConfigureArena configureArena() {
        return configureArena;
    }

    public GetMatchStatus getMatchStatus() {
        return getMatchStatus;
    }

    public RecoverPersistedMatch recoverPersistedMatch() {
        return recoverPersistedMatch;
    }

    public FinalizeMatchPersistence finalizeMatchPersistence() {
        return finalizeMatchPersistence;
    }

    public ForceMatchVictory forceMatchVictory() {
        return forceMatchVictory;
    }

    public BootstrapMatch bootstrapMatch() {
        return bootstrapMatch;
    }

    public SynchronizeDayTime synchronizeDayTime() {
        return synchronizeDayTime;
    }

    public PauseMatch pauseMatch() {
        return pauseMatch;
    }

    public UnpauseMatch unpauseMatch() {
        return unpauseMatch;
    }
}
