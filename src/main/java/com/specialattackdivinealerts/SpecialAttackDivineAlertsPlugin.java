package com.specialattackdivinealerts;

import com.google.inject.Provides;
import java.awt.EventQueue;
import net.runelite.client.audio.AudioPlayer;
import java.awt.event.InputEvent;
import java.io.File;
import javax.inject.Inject;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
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
    @Inject private ConfigManager manager;
    @Inject private AudioPlayer player;
    private volatile AlertSoundManager audio;
    private boolean ready;

    @Provides
    SpecialAttackDivineAlertsConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(SpecialAttackDivineAlertsConfig.class);
    }

    @Override
    protected void startUp()
    {
        audio = new AlertSoundManager(player);
        reset();
    }

    @Override
    protected void shutDown()
    {
        reset();
        audio.close();
        audio = null;
    }

    private volatile int profileVersion;

    @Subscribe
    public void onProfileChanged(ProfileChanged event)
    {
        profileVersion++;
    }

    // RuneLite has no momentary config button. Both checkbox edges are actions,
    // but only during direct mouse/keyboard input, never profile loads or sync.
    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (!"specialattackdivinealerts".equals(event.getGroup())
            || !("browse".equals(event.getKey()) || "preview".equals(event.getKey()))
            || event.getNewValue() == null || !SwingUtilities.isEventDispatchThread()
            || !(EventQueue.getCurrentEvent() instanceof InputEvent)) return;

        AlertSoundManager current = audio;
        if (current == null) return;
        AlertTarget target = config.target();
        int version = profileVersion;
        SwingUtilities.invokeLater(() -> {
            if (version != profileVersion || current != audio) return;
            if ("preview".equals(event.getKey()))
                current.play(target.percent, config);
            else
                chooseWav(target, current, version);
        });
    }

    private void chooseWav(AlertTarget target, AlertSoundManager current, int version)
    {
        if (current != audio) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose WAV for " + target);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("WAV audio (*.wav)", "wav"));
        java.awt.Component owner = client.getCanvas();
        if (chooser.showOpenDialog(owner) != JFileChooser.APPROVE_OPTION || current != audio || version != profileVersion) return;
        File file = chooser.getSelectedFile();
        if (file == null || !file.isFile() || !file.canRead() || !chooser.getFileFilter().accept(file))
        {
            JOptionPane.showMessageDialog(owner, "Choose a readable .wav file.", "Sound file",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        target.select(manager, file);
        JOptionPane.showMessageDialog(owner, "Custom Sound selected for " + target + ": " + file.getName()
            + "\nClick Preview to listen. Reopen settings to refresh the displayed path and dropdown.");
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
            audio.playAutomatic(0, config);
    }

    @Subscribe
    public void onVarbitChanged(VarbitChanged event)
    {
        if (ready && event.getVarpId() == VarPlayerID.SA_ENERGY)
        {
            int threshold = special.update(event.getValue(), config);
            if (threshold != 0) audio.playAutomatic(threshold, config);
        }
    }
}
