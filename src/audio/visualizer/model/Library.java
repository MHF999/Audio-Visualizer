package audio.visualizer.model;

import audio.visualizer.GUI;
import audio.visualizer.model.AudioFile;
import java.util.ArrayList;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.File;
import java.io.IOException;


/**
 * Is composed of AudioFile objects and provides management functionality for the underlying .wav files.
 * 
 * Upon initialization, Library will read all .wav files from
 * the directory at **\**\Library into an ArrayList.
 * This directory is navigated to from the location of the 
 * class containing main().
 * 
 * Includes methods that support AudioFile selection, importing,'
 * renaming, and deletion.
 * 
 * 
 * @author Team 7
 */
public class Library
{    
    private Path libraryPath;
    private ArrayList<AudioFile> audioFiles;
    private AudioFile selectedAudioFile;

    /**
     * Creates a Library object and reads all .wav files present
     * in **\**\Library into an ArrayList.
     */
    public Library() {
        String filepath;
        AudioFile audioFile;
        audioFiles = new ArrayList<AudioFile>();

        try {
            filepath = new File(GUI.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParentFile().getParentFile().getAbsolutePath();
            libraryPath = Paths.get(filepath + File.separator + "Library");
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        for (File file : libraryPath.toFile().listFiles()) {
            audioFile = new AudioFile(Paths.get(file.getAbsolutePath()));

            if (audioFile.isWav()) {
                audioFiles.add(audioFile);
            }
        }
    }

    /**
     * Returns the absolute path to the **\**\Library directory.
     * @return 
     */
    public String getLibraryLocation() {
        return libraryPath.toAbsolutePath().toString();
    }

    /**
     * Selects and returns an AudioFile in the Library from its String name.
     * 
     * @param name
     * @return 
     */
    public AudioFile select(String name) {
        for (AudioFile audioFile : audioFiles) {
            if (audioFile.getName().equals(name)) {
                selectedAudioFile = audioFile;
                return audioFile;
            }
        }
        return null; // handles errors if AudioFile cannot be found.
    }
    
    /**
     * Returns the selected AudioFile object.
     * 
     * @return 
     */
    public AudioFile getSelected() {
        return selectedAudioFile;
    }

    /**
     * Imports a .wav file into the Library from a String filepath by copying
     * the file into the **\**\Library directory, creating a corresponding
     * AudioFile object, and adding it to Library's AudioFile ArrayList.
     * 
     * Checks to ensure that there are no file overwrites due to identical filenames.
     * 
     * @param filepath 
     */
    public void importWav(String filepath) {
        AudioFile sourceAudioFile = new AudioFile(filepath);
        String name = sourceAudioFile.getName();
        boolean uniqueName = true;

        if (sourceAudioFile.isWav()) {
            for (AudioFile audioFile : audioFiles) {
                if (audioFile.getName().equals(name)) {
                    uniqueName = false;
                }
            }

            if (uniqueName) {
                try {
                    AudioFile targetAudioFile = new AudioFile(Paths.get(libraryPath.toAbsolutePath().toString() + File.separator + sourceAudioFile.getName()));
                    Files.copy(sourceAudioFile.getPath(), targetAudioFile.getPath());
                    audioFiles.add(targetAudioFile);
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    /**
     * Renames an AudioFile (and the underlying .wav file) to match
     * the String newName.
     * 
     * Checks to ensure that there are no file overwrites due to identical filenames.
     * 
     * @param oldAudioFile
     * @param newName 
     */
    public void rename(AudioFile oldAudioFile, String newName) {
        boolean inLibrary = false;
        boolean uniqueName = true;

        AudioFile newAudioFile = new AudioFile(Paths.get(libraryPath.toAbsolutePath().toString() + File.separator + newName));

        if (newAudioFile.isWav()) {
            for (AudioFile audioFile : audioFiles) {
                if (audioFile == oldAudioFile) {
                    inLibrary = true;
                }

                if (audioFile.getName() == newName) {
                    uniqueName = false;
                }
            }

            if (inLibrary && uniqueName) {
                try {
                    Files.move(oldAudioFile.getPath(), newAudioFile.getPath());
                } catch (Exception e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    /**
     * Deletes an AudioFile (and its underlying .wav file) from Library.
     * 
     * @param oldAudioFile 
     */
    public void delete(AudioFile oldAudioFile) {
        if (audioFiles.remove(oldAudioFile)) {
            try {
                Files.delete(oldAudioFile.getPath());
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }

    
    /**
     * Returns Library's ArrayList of AudioFile objects.
     * 
     * @return 
     */
    public ArrayList<AudioFile> getAudioFiles() {
        return audioFiles;
    }
}
