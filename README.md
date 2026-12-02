### Audio Visualizer Project

This is a graphical tool that generates audio visualizations from .wav files through an FFT analysis.





### Installation Guide

Extract the "Audio-Visualizer.zip" file into an empty folder named "Audio-Visualizer". Then open that folder as a Java project in the NetBeans IDE. After a clean and build, running the code from the GUI class's main() will launch the software.



To run the software as a double-clickable .jar file instead, first create an empty folder. Then copy the "dist" and "Library" folders from the "Audio-Visualizer.zip" file into the newly created folder. From there, simply double click the "Audio-Visualizer.jar" file within the "dist" folder to launch the software.





### Features Overview

* Audio player with play, pause, stop, skip 10s, back 10s, volume adjust, and seek bar.
* FFT-based audio visualizer with 4 styles, default gradient color, mono color picker, and band count (valid from 4-100).
* Default library with 10 built-in audio files and custom library with import (.wav files only) and delete.





### Technical Notes

First, the javax.sound.sampled API only supports 8-bit, 16-bit, and (on Unix) 24-bit PCM audio. If your .wav file does not play, then please convert it to a standard format and try again. There are several free converters online, including the following: https://tinyurl.com/2z2nyadk and https://tinyurl.com/y9xt6pn6



Second, the mirrored and radial audio visualizer styles are both symmetric, so the bars on their left and right halves are repeated. Because of this design, the number of actual bars present for these visualizer styles only updates when the band count is a multiple of 2.



Third, the "Legacy" folder inside the "Audio-Visualizer.zip" file contains scraps of obsolete code that were kept either for reference or testing purposes. It can be disregarded.





### Default Library

* default\_1.wav: "Never Gonna Give You Up" | Rick Astley | https://tinyurl.com/cuhxj643
* default\_2.wav: "Guy thinks I can't play Rush E" | Fanchen | https://tinyurl.com/36ekjxh9
* default\_3.wav: "Monster Hunter Frontier Z Main Theme" | Capcom | https://tinyurl.com/3bfakr7r
* default\_4.wav: "Prelude" | Square Enix | https://tinyurl.com/yc3ke7jv
* default\_5.wav: "Canidate's Concerto" | Konami | https://tinyurl.com/35xc3fr9
* default\_6.wav: "Hanging on the Telephone" | Jack Lee | https://tinyurl.com/ne6v5y8j
* default\_7.wav: "Mahakala" | The Gyütö Monks | https://tinyurl.com/535tf3dp
* default\_8.wav: "Beat It" | Michael Jackson | https://tinyurl.com/2v5m5jau
* default\_9.wav: "For Whom The Bell Tolls" | Metallica | https://tinyurl.com/yc5vvaea
* default\_10.wav: "Valstrax Theme (20th Anniversary Ver.)" | Capcom | https://tinyurl.com/22jw75mn

