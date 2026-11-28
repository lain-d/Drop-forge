# Drop Forge

An automatic dubstep generator that runs entirely in the browser. Press play and it writes, synthesises and plays an endless set of tracks, each with its own style, sound design, drum kit and structure. There are no samples: every sound is generated with the Web Audio API.

**Play it:** https://lain-d.github.io/Drop-forge/ (once GitHub Pages is switched on in the repo settings)

## What it does

- **Seven styles:** Brostep, Riddim, Melodic, Tearout, Classic UK, Drumstep and Hybrid trap, or Auto mix, which changes style every track.
- **Per-track sound design:** every track designs 2 to 7 new bass patches (wobble, FM and formant growls, yoi, reese, neuro, screech, laser, metal, 808), plus its own synthesised drum kit, chord and lead sounds, scale and arrangement.
- **Arrangements:** classic, cold open, fake-out drop, three drops, or long melodic. Later drops can switch up into double-time, four-on-the-floor, riddim or Jersey bounce sections.
- **Ass throwing mode:** groove-first tracks with syncopated bounce kicks, 808s locked to the kick, claps, hat rolls and dark, sultry harmony.
- **DJ mode:** pick several styles for one continuous set at a shared tempo. Tracks crossfade over 4, 8 or 16 bars with a bass swap halfway through. Export a whole set of 2 to 30 tracks as WebM (Opus) or WAV.
- **Camelot wheel:** each new track moves one step round the wheel, or stays in key.
- **Bass processing:** resonant filters, comb resonators and formant growls with a resonant low-pass body, distortion after the filter, then OTT-style 3-band upward and downward compression on the bass bus. Resonance and OTT have their own controls.
- **Drum processing:** per-drum EQ, a slow-attack glue compressor, tape saturation, parallel compression and a snare room.
- **Mastering chain:** subsonic filter, EQ, stereo width with mono bass, 3-band compressor, glue, tape, limiter and ceiling. It has presets, A/B bypass and loudness, peak and gain-reduction meters.
- **Export:** any track as a 44.1 kHz 16-bit WAV inside a zip, printed through the master chain.

## Running it

It's a single self-contained `index.html` with no build step and no dependencies. Open it in a browser, or serve the folder with any static web server.

## License

MIT
