# Restoring the bundled recitations

`app/src/main/assets/audio/` (701 MP3s, ~116 MB) is not included in this zip to
keep the download small. Regenerate it with:

    python3 tools/fetch_audio.py 250      # downloads all 701 from gita/gita
    python3 tools/build_audio_assets.py   # copies into assets + writes manifest.json

Both scripts are resumable and verify every file against the upstream sizes.
`build_audio_assets.py` also asserts the chapter/verse alignment before copying.
Source: https://github.com/gita/gita (Unlicense).
