package audio.visualizer.model;

import java.nio.file.Paths;
import java.nio.file.Path;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Represents an audio file and provides methods for retrieving and decoding
 * its audio data.
 *
 * This class stores the file path and provides access to file information,
 * including its name, path, frame length, and sample rate. It also decodes
 * supported audio data into normalized mono samples for frequency analysis.
 *
 * Audio decoding currently supports signed 16-bit PCM audio.
 *
 * @author Landon
 */
public class AudioFile
{
    /** Stores the path to the audio file. */
    private Path file;

    /** Stores the cached array of decoded mono audio samples. */
    private double[] monoDataCopy;

    /**
     * Creates an AudioFile using a file path represented as a String.
     *
     * Initializes the file path used to access the audio file.
     *
     * @param filepath the path to the audio file
     */
    public AudioFile(String filepath)
    {
        file = Paths.get(filepath);
    }

    /**
     * Creates an AudioFile using a Path object.
     *
     * Initializes the file path used to access the audio file.
     *
     * @param path the Path representing the audio file location
     */
    public AudioFile(Path path)
    {
        file = path;
    }

    /**
     * Determines whether the audio file has a WAV file extension.
     *
     * Checks the file extension to identify files ending in .wav or .WAV.
     *
     * @return true if the file has a recognized WAV extension; false otherwise
     */
    public boolean isWav()
    {
        boolean isWAV = false;
        String filepath = getFile().getAbsolutePath();

        int periodIndex = filepath.lastIndexOf(".");

        if (filepath.substring(periodIndex+1).equals("wav") ||
                filepath.substring(periodIndex+1).equals("WAV"))
        {
            isWAV = true;
        }

        return isWAV;
    }

    /**
     * Retrieves the name of the audio file.
     *
     * Returns the final component of the stored file path.
     *
     * @return the audio file name
     */
    public String getName()
    {
        return file.getFileName().toString();
    }

    /**
     * Retrieves the stored path to the audio file.
     *
     * Returns the Path object used to locate the file.
     *
     * @return the audio file path
     */
    public Path getPath()
    {
        return file;
    }

    /**
     * Retrieves the audio file as a File object.
     *
     * Converts the stored Path into a File representation.
     *
     * @return the audio file as a File object
     */
    public File getFile()
    {
        return file.toFile();
    }

    /**
     * Retrieves the total number of audio frames in the file.
     *
     * Reads the audio stream to obtain its frame length.
     * The file must be readable and use a supported audio format.
     *
     * @return the total number of audio frames
     * @throws IllegalStateException if the frame length cannot be determined
     *         or the file cannot be read
     */
    public long getFrameLength() {

        try (AudioInputStream audio = AudioSystem.getAudioInputStream(getFile()))
        {
            long frameLength = audio.getFrameLength();

            if (frameLength < 0) {
                throw new IllegalStateException("Failed to retrieve audio duration: " + file);
            }

            return frameLength;
        }

        catch (UnsupportedAudioFileException | IOException e) {
            throw new IllegalStateException("Could not read WAV file: " + file, e);
        }
    }

    /**
     * Retrieves the sample rate of the audio file.
     *
     * Reads the audio format information and returns the number of samples
     * processed per second.
     *
     * @return the audio sample rate in samples per second
     * @throws IllegalStateException if the audio format is unsupported
     *         or the file cannot be read
     */
    public int getSampleRate() {

        try (AudioInputStream audio = AudioSystem.getAudioInputStream(getFile())) {
            return (int) audio.getFormat().getSampleRate();
        }

        catch (UnsupportedAudioFileException | IOException e) {
            throw new IllegalStateException("Could not read file: " + file, e);
        }
    }

    /**
     * Retrieves a copy of the decoded mono audio samples.
     *
     * Decodes the audio data if it has not already been cached. Returns a
     * separate copy so that changes to the returned array do not modify
     * the cached audio samples.
     *
     * @return a copy of the normalized mono audio samples
     * @throws UnsupportedAudioFileException if the audio format is unsupported
     * @throws IOException if the audio data cannot be read or decoded
     */
    public double[] getMonoDataCopy() throws UnsupportedAudioFileException, IOException {
        if (monoDataCopy == null) {
            monoDataCopy = decodeMonoData();
        }

        return monoDataCopy.clone();
    }

    /**
     * Decodes the audio file into normalized mono audio samples.
     *
     * Reads the audio data, converts its samples into floating-point values,
     * and combines multiple channels into a single mono channel.
     * The audio file must use signed 16-bit PCM encoding and a supported
     * channel and frame layout.
     *
     * @return an array of normalized mono audio samples
     * @throws UnsupportedAudioFileException if the audio encoding, sample
     *         size, channel count, or frame layout is unsupported
     * @throws IOException if the audio data cannot be read or contains
     *         an incomplete frame
     */
    public double[] decodeMonoData() throws UnsupportedAudioFileException, IOException {

        try (AudioInputStream audio = AudioSystem.getAudioInputStream(getFile())) {

            AudioFormat format = audio.getFormat();

            int channels = format.getChannels();
            int bytesPerSample = format.getSampleSizeInBits() / 8;
            int frameSize = format.getFrameSize();

            if (format.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || format.getSampleSizeInBits() != 16) {
                throw new UnsupportedAudioFileException("Only 16-bit WAV files are currently supported.");
            }

            if (channels < 1 || bytesPerSample != 2 || frameSize != channels * bytesPerSample) {
                throw new UnsupportedAudioFileException("Unsupported channel or frame layout.");
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();

            byte[] bytes = new byte[8192];
            int bytesRead;

            while ((bytesRead = audio.read(bytes)) != -1) {
                if (bytesRead > 0) {
                    output.write(bytes, 0, bytesRead);
                }
            }

            byte[] audioBytes = output.toByteArray();

            if (audioBytes.length % frameSize != 0) {
                throw new IOException(
                        "Audio data ends with an incomplete frame.");
            }

            int frameCount = audioBytes.length / frameSize;
            short[] rawSamples = new short[audioBytes.length / 2];

            ByteOrder byteOrder;

            if (format.isBigEndian()) {
                byteOrder = ByteOrder.BIG_ENDIAN;
            } else {
                byteOrder = ByteOrder.LITTLE_ENDIAN;
            }

            ByteBuffer buffer = ByteBuffer.wrap(audioBytes);
            buffer.order(byteOrder);
            buffer.asShortBuffer().get(rawSamples);

            double[] mono = new double[frameCount];

            for (int frame = 0; frame < frameCount; frame++) {
                double sum = 0.0;

                for (int channel = 0; channel < channels; channel++) {
                    int index = frame * channels + channel;
                    sum += rawSamples[index] / 32768.0;
                }

                mono[frame] = sum / channels;
            }

            return mono;
        }
    }
}
