package audio.visualizer.model;

import audio.visualizer.model.AudioFile;
import java.io.*;
import javax.sound.sampled.*;

/**
 * Generates audio lines for AudioFile objects while allowing for fine playback control.
 * 
 * Using the javax.sound.sampled library, Player will
 * accept an AudioFile, opening both an input stream for the
 * audio data and a Clip for the audio output.
 * 
 * play, pause, stop, skipForward, and skipBack can then
 * be called in any order. The class internally tracks its
 * playing/paused state to determine whether an command
 * should be executed. 
 * 
 * Current playback position can also be retrieved in various
 * time or frame formats using the provided accessor methods.
 * 
 * @author Team 7
 */
public class Player {

    private AudioFile audioFile;
    private AudioInputStream inputStream;
    private Clip clip;
    private String playerState;
    private long microPosition;
    /** Playback volume, 0.0 (silent) to 1.0 (full). Re-applied every time a new Clip is opened. */
    private double volume = 1.0;
    
    /**
     * Creates a Player object, taking an AudioFile as input.
     * 
     * @param audioFile
     * @throws UnsupportedAudioFileException
     * @throws LineUnavailableException
     * @throws IOException 
     */
    public Player(AudioFile audioFile) throws UnsupportedAudioFileException, LineUnavailableException, IOException {
        this.audioFile = audioFile;
        playerState = "paused";
        microPosition = 0L;
    }

    /**
     * Starts audio playback if Player is not currently playing.
     * Resumes playback at same position if paused.
     * 
     * @throws LineUnavailableException
     * @throws UnsupportedAudioFileException
     * @throws IOException 
     */
    public void play() throws LineUnavailableException, UnsupportedAudioFileException, IOException {
        if (!playerState.equals("playing")) {
            inputStream = AudioSystem.getAudioInputStream(audioFile.getFile());
            clip = AudioSystem.getClip();
            clip.open(inputStream);
            applyVolume();
            clip.setMicrosecondPosition(microPosition);
            clip.start();

            playerState = "playing";
        }
    }

    /**
     * Sets the playback volume. Takes effect immediately if audio is playing and
     * is remembered for every later Clip, so pausing, resuming and skipping keep it.
     * The visualizer is not affected because the FFT reads the audio data directly.
     *
     * @param volume 0.0 (silent) to 1.0 (full volume); values outside are clamped
     */
    public void setVolume(double volume) {
        this.volume = Math.max(0.0, Math.min(1.0, volume));
        applyVolume();
    }

    /**
     * @return the current volume, 0.0 to 1.0
     */
    public double getVolume() {
        return volume;
    }

    /** Converts the 0.0-1.0 volume to decibels and applies it to the open Clip, if any. */
    private void applyVolume() {
        if (clip != null && clip.isOpen() && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float dB = volume <= 0.0001 ? gain.getMinimum() : (float) (20.0 * Math.log10(volume));
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
        }
    }

    /**
     * Pauses the playback if Player was not already paused.
     * 
     * @throws LineUnavailableException
     * @throws UnsupportedAudioFileException
     * @throws IOException 
     */
    public void pause() throws LineUnavailableException, UnsupportedAudioFileException, IOException {
        if (!playerState.equals("paused")) {
            microPosition = clip.getMicrosecondPosition();
            clip.stop();
            clip.close();

            playerState = "paused";
        }
    }

    /**
     * Completely stops the audio playback.
     * 
     * @throws LineUnavailableException
     * @throws UnsupportedAudioFileException
     * @throws IOException 
     */
    public void stop() throws LineUnavailableException, UnsupportedAudioFileException, IOException {
        pause();
        microPosition = 0L;
    }

    /**
     * Skips playback backwards by 10 seconds if more than 10 seconds into AudioFile.
     * Remains paused if paused or playing if playing.
     * 
     * @throws LineUnavailableException
     * @throws UnsupportedAudioFileException
     * @throws IOException 
     */
    public void skipBack() throws LineUnavailableException, UnsupportedAudioFileException, IOException {
        String initialPlayerState = playerState;

        pause();

        if (microPosition - 10000000L >= 0) {
            microPosition -= 10000000L;
        }

        if (initialPlayerState.equals("playing")) {
            play();
        }
    }

    /**
     * Skips playback forwards by 10 seconds if more than 10 seconds left in AudioFile.
     * Remains paused if paused or playing if playing.
     * 
     * @throws LineUnavailableException
     * @throws UnsupportedAudioFileException
     * @throws IOException 
     */
    public void skipForward() throws LineUnavailableException, UnsupportedAudioFileException, IOException {
        String initialPlayerState = playerState;

        pause();

        if (microPosition + 10000000L < (audioFile.getFrameLength() / audioFile.getSampleRate()) * 1000000) {
            microPosition += 10000000L;
        }

        if (initialPlayerState.equals("playing")) {
            play();
        }
    }

    /**
     * Returns the current audio playback time in seconds.
     * 
     * @return 
     */
    public double getCurrentTime() {
        double currentTime;
        currentTime = clip.getMicrosecondPosition() / 1000000.0d;

        return currentTime;
    }

    /**
     * Returns the total length of the AudioFile in seconds.
     * 
     * @return 
     */
    public double getTotalTime() {
        double totalTime;
        totalTime = audioFile.getFrameLength() / (double) audioFile.getSampleRate();

        return totalTime;
    }

    /**
     * Returns the AudioFile that the Player is using.
     * 
     * @return 
     */
    public AudioFile getAudioFile() {
        return audioFile;
    }

    /**
     * Returns the current audio playback frame number.
     * 
     * @return 
     */
    public long getCurrentFrame() {
        long currentPosition;

        if (playerState.equals("playing")) {
            currentPosition = clip.getLongFramePosition(); // While playing, get current position.
        } else {
            currentPosition = Math.round(microPosition * audioFile.getSampleRate() / 1000000.0); // Convert microPosition to frames using sample rate.
        }

        return currentPosition;
    }
    
    /**
     * Returns the Player's state, either "playing" or "paused".
     * 
     * @return 
     */
    public String getPlayerState() {
        return playerState;
    }

    /**
     * Sets the current playback position to the input number of milliseconds.
     * 
     * @param millis 
     */
    public void seekTo(long millis) {
        microPosition = millis * 1000L;
        if (playerState.equals("playing")) {
            clip.setMicrosecondPosition(microPosition);
        }
    }
}
