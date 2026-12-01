package audio.visualizer.model;

import audio.visualizer.graphics.Visualizer;
import java.io.IOException;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.apache.commons.math4.transform.FastFourierTransform;
import org.apache.commons.numbers.complex.Complex;

/**
 * Analyzes audio samples and provides frequency-band magnitudes for Visualizer.
 *
 * This class receives audio data from Player, repeatedly transforms successive portions
 * of the audio signal into the frequency domain, and groups the resulting
 * magnitudes into logarithmically spaced frequency bands.

 * The class implements Visualizer.FrequencyDataSource so that visualizers
 * can retrieve updated frequency data through the nextFrame() method.

 * Each FFT operation uses a fixed-size sample chunk. Frequency-band magnitudes
 * returned to the visualizer are scaled to values between 0.0 and 1.0.
 * 
 * @author Team 7
 */
public class FFT implements Visualizer.FrequencyDataSource
{
    
    /** Supplies the audio file and current playback position for frequency analysis. */
    private final Player player;

    /** Stores all mono audio samples retrieved from the audio file. */
    private final double[] allSamples;

    /** Stores the current chunk of audio samples being analyzed. */
    private double[] samples;

    /** Stores the audio sample rate in samples per second. */
    private final int sampleRate;

    /** Stores the complex frequency components produced by the FFT transformation. */
    private Complex[] transformedData;

    /** Defines the number of audio samples analyzed during each FFT operation. */
    private static final int CHUNK_SIZE = 8192;

    /** Defines the minimum frequency included in the displayed frequency bands, in hertz. */
    private static final double MIN_FREQUENCY = 30.0;

    /** Defines the multiplier applied to frequency magnitudes before logarithmic scaling. */
    private static final double GAIN = 5.0;

    /** Defines the multiplier controlling logarithmic magnitude scaling. */
    private static final double MAGNITUDE_SCALE = 20.0;

    /** Stores the number of frequency bands produced for the visualizer. */
    private int bandCount = 30;
    
    /**
    * Constructor; initializes frequency analysis using a specified audio player.
    * Establishes the audio source and frequency-band configuration used
    * to produce visualization data.
    * 
    * The player must not be null, must contain a valid audio file, and
    * the audio file must contain samples. The requested band count must
    * be positive.
    * 
    * Stores the audio samples, sample rate, player, and requested band
    * count for subsequent frequency analysis.
    *
    * @param player the player supplying the audio file and playback position.
    * @param actualBandCount the positive number of frequency bands to produce.
    * @throws IllegalArgumentException if the player or its audio file is null,
    *         the audio file contains no samples, or the band count is not positive.
    * @throws UnsupportedAudioFileException if the audio file format is unsupported.
    * @throws IOException if an error occurs while retrieving audio sample data.
    */
    public FFT(Player player, int actualBandCount) throws UnsupportedAudioFileException, IOException {        
       if (player == null) {
            throw new IllegalArgumentException("Null Player.");
        }

        if (actualBandCount <= 0) {
            throw new IllegalArgumentException(
                    "Band count must be positive.");
        }

        this.player = player;

        AudioFile audioFile = player.getAudioFile();

        if (audioFile == null) {
            throw new IllegalArgumentException("Player has no AudioFile.");
        }

        this.allSamples = audioFile.getMonoDataCopy();
        this.sampleRate = audioFile.getSampleRate();
        this.bandCount = actualBandCount;

        if (allSamples.length == 0) {
            throw new IllegalArgumentException(
                    "Audio file contains no samples.");
        }
    }

    /**
    * Loads the audio samples beginning at the player's current playback position.
    * Selects a portion of the audio signal for the next frequency analysis.
    *
    * The player's current playback position must not be negative.
    * 
    * Stores a new chunk of audio samples. If fewer than CHUNK_SIZE samples
    * remain, the unused portion is filled with zeros. If playback has ended,
    * the entire chunk is zero-filled. Previously calculated FFT results
    * are invalidated.
    *
    * @throws IllegalStateException if the playback position is negative.
    */
    public void loadData() {
        long currentFrame = player.getCurrentFrame();

        if (currentFrame < 0) {
            throw new IllegalStateException(
                    "Player position cannot be negative.");
        }

        samples = new double[CHUNK_SIZE];

        if (currentFrame >= allSamples.length) {
            transformedData = null;
            return;
        }

        int firstSample = Math.toIntExact(currentFrame);

        int available = Math.min(
                CHUNK_SIZE, allSamples.length - firstSample);

        System.arraycopy(
                allSamples, firstSample, samples, 0, available);

        transformedData = null;
    }

    /**
    * Transforms the loaded audio samples into frequency-domain data.
    * Calculates the frequency components present in the current audio chunk.
    * 
    * Audio samples must have been loaded using loadData().
    * 
    * Stores the complex-valued frequency components produced by the FFT,
    * replacing any previously calculated transformation.
    *
    * @throws IllegalStateException if no audio samples have been loaded
    */
    public void runFFT() {

        if (samples == null) {
            throw new IllegalStateException(
                    "Call loadData() before runFFT().");
        }

        FastFourierTransform transform =
                new FastFourierTransform(FastFourierTransform.Norm.STD);

        transformedData = transform.apply(samples);
    }
    
    /**
     * Calculates the magnitudes of the positive-frequency components.
     * Converts the complex frequency-domain results into magnitudes
     * that describe the strength of individual frequency components.
     *
     * Audio samples must have been loaded and transformed using loadData()
     * and runFFT().
     *
     * Returns a new array containing normalized magnitudes from the DC
     * component through the Nyquist frequency. Non-DC, non-Nyquist
     * components are doubled to account for the omitted negative-frequency
     * components. The stored FFT results are not modified.
     *
     * @return an array of normalized frequency magnitudes
     * @throws IllegalStateException if samples have not been loaded and transformed
     */
    public double[] getFreq() {

        if (transformedData == null || samples == null) {
            throw new IllegalStateException(
                    "Call loadData() and runFFT() before getFreq().");
        }

        int n = samples.length;
        int binCount = n / 2 + 1;

        double[] magnitudes = new double[binCount];

        for (int i = 0; i < binCount; i++) {

            boolean isDc = i == 0;
            boolean isNyquist = i == n / 2;

            double scale;

            if (isDc || isNyquist) {
                scale = 1.0;
            } else {
                scale = 2.0;
            }

            magnitudes[i] =
                    transformedData[i].abs() * scale / n;
        }

        return magnitudes;
    }

    /**
     * Calculates the highest frequency represented in the audio spectrum.
     * Determines the Nyquist frequency, which defines the upper frequency
     * boundary of the sampled audio signal.
     * 
     * The audio sample rate must be positive.
     * 
     * Returns one-half of the audio sample rate, expressed in hertz.
     *
     * @return the Nyquist frequency in hertz
     * @throws IllegalStateException if the sample rate is not positive
     */
    public double getNyquistFrequency() {

        if (sampleRate <= 0) {
            throw new IllegalStateException(
                    "No audio data; could not get Nyquist frequency.");
        }

        return sampleRate / 2.0;
    }

    /**
    * Groups frequency magnitudes into logarithmically spaced frequency bands.
    * Produces a smaller collection of frequency values suitable for
    * displaying the audio spectrum in a visualizer.
    * 
    * The requested band count must be positive. Frequency data must have
    * already been calculated, and the Nyquist frequency must exceed
    * MIN_FREQUENCY.
    * 
    * Returns a new array containing one scaled magnitude per frequency
    * band. Each value is clamped between 0.0 and 1.0. The stored frequency
    * data is not modified.
    *
    * @param bandCount the positive number of frequency bands to produce
    * @return an array containing one scaled magnitude for each frequency band
    * @throws IllegalArgumentException if the requested band count is not positive
    * @throws IllegalStateException if frequency data is unavailable or the
    *         Nyquist frequency does not exceed the minimum band frequency
    */
   public double[] getBands(int bandCount) {

           if (bandCount <= 0) {
               throw new IllegalArgumentException(
                       "Band count must be positive.");
           }

           double[] magnitudes = getFreq();
           double[] bands = new double[bandCount];

           double nyquist = getNyquistFrequency();

           if (nyquist <= MIN_FREQUENCY) {
               throw new IllegalStateException(
                       "Nyquist frequency must exceed the minimum band frequency.");
           }

           double binWidth = sampleRate / (double) samples.length;

           for (int band = 0; band < bandCount; band++) {

               // Calculate logarithmically spaced frequency boundaries.
               double lowFrequency = MIN_FREQUENCY
                       * Math.pow(nyquist / MIN_FREQUENCY,
                               band / (double) bandCount);

               double highFrequency = MIN_FREQUENCY
                       * Math.pow(nyquist / MIN_FREQUENCY,
                               (band + 1) / (double) bandCount);

               int startBin = (int) Math.ceil(lowFrequency / binWidth);

               int endBin;

               if (band == bandCount - 1) {
                   // Include the final bin at the Nyquist frequency.
                   endBin = magnitudes.length;
               } else {
                   // The upper frequency boundary is exclusive.
                   endBin = (int) Math.ceil(highFrequency / binWidth);
               }

               // Exclude DC and keep bin boundaries within the spectrum.
               startBin = Math.max(1, startBin);
               endBin = Math.min(magnitudes.length, endBin);

               double strongestMagnitude = 0.0;

               // Select the strongest frequency component in this band.
               for (int bin = startBin; bin < endBin; bin++) {
                   strongestMagnitude = Math.max(
                           strongestMagnitude, magnitudes[bin]);
               }

               double magnitude = strongestMagnitude * GAIN;

               // Logarithmic scaling makes quieter frequencies more visible.
               double scaledMagnitude =
                       Math.log1p(magnitude * MAGNITUDE_SCALE)
                       / Math.log1p(MAGNITUDE_SCALE);

               bands[band] = Math.max(
                       0.0, Math.min(1.0, scaledMagnitude));
           }

           return bands;
       }
   
    /**
    * Changes the number of frequency bands produced by subsequent frame updates.
    * Adjusts the frequency resolution supplied to the visualizer.
    * 
    * The requested band count must be positive.
    * 
    * Updates the stored band count used by nextFrame(). Previously returned     
    * frequency arrays remain unchanged.
    *
    * @param newBandCount the positive number of frequency bands to produce
    * @throws IllegalArgumentException if the requested band count is not positive
    */
   public void updateBands(int newBandCount) {

    if (newBandCount <= 0) {
        throw new IllegalArgumentException(
                "Band count must be positive.");
    }

    bandCount = newBandCount;
}
   
    /**
    * Produces frequency-band data for the player's current playback position.
    * Provides the visualizer with an updated representation of the audio spectrum.
    * 
    * The player must have a valid audio file and a nonnegative playback position.
    * 
    * Loads an audio chunk, calculates its frequency components, and groups
    * their magnitudes into the configured number of frequency bands.
    * Returns a new array of scaled frequency magnitudes between 0.0 and 1.0.
    *
    * @return the scaled frequency magnitudes for the current playback position
    */
    @Override
    public double[] nextFrame() {
        loadData();
        runFFT();
        
        return getBands(bandCount);
    }

}