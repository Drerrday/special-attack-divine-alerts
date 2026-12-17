package com.specialattackdivinealerts;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.*;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(name = "Special Attack & Divine Alerts",
    description = "Customizable audio alerts for special attack energy thresholds and divine potion expiration warnings. Audio generated using elevenlabs.io.",
    tags = {"spec", "divine", "potion", "audio"})
public class SpecialAttackDivineAlertsPlugin extends Plugin
{
    @Inject private Client client;
    @Inject private SpecialAttackDivineAlertsConfig config;
    private final SpecialAttackMonitor special = new SpecialAttackMonitor();
    private final DivinePotionMonitor divine = new DivinePotionMonitor();
    private AlertSoundManager audio;
    private boolean ready;
    @Inject private ClientToolbar toolbar;
    @Inject private ConfigManager manager;
    private SoundPickerPanel picker;
    private NavigationButton navigation;

    @Provides
    SpecialAttackDivineAlertsConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(SpecialAttackDivineAlertsConfig.class);
    }

    @Override
    protected void startUp()
    {
        picker = new SoundPickerPanel(manager);
        navigation = NavigationButton.builder()
            .tooltip("Special Attack & Divine Alerts — Choose WAV files")
            .icon(ImageUtil.loadImageResource(getClass(), "/alert-picker.png"))
            .panel(picker)
            .build();
        toolbar.addNavigation(navigation);
        audio = new AlertSoundManager();
        reset();
    }

    @Override
    protected void shutDown()
    {
        reset();
        picker.deactivate();
        toolbar.removeNavigation(navigation);
        audio.close();
    }

    private void reset()
    {
        ready = false;
        special.reset();
        divine.reset();
        audio.cancel();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN && event.getGameState() != GameState.LOADING)
            reset();
    }

    @Subscribe
    public void onActorDeath(ActorDeath event)
    {
        if (event.getActor() == client.getLocalPlayer()) reset();
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null
            || client.getLocalPlayer().isDead()) return;
        if (!ready)
        {
            special.update(client.getVarpValue(VarPlayerID.SA_ENERGY), config);
            ready = true;
        }
        if (divine.update(client::getVarbitValue, config.seconds(), config.divine()))
            audio.play(0, config);
    }

    @Subscribe
    public void onVarbitChanged(VarbitChanged event)
    {
        if (ready && event.getVarpId() == VarPlayerID.SA_ENERGY)
        {
            int threshold = special.update(event.getValue(), config);
            if (threshold != 0) audio.play(threshold, config);
        }
    }
}
