# Pixel Style Android Adaptive Icon

The 54×54 master uses a 2dp grid on a 108dp × 108dp canvas, with a one-pixel shift to the right for optical centering.
The adaptive foreground and monochrome layers scale the master to 96% around the canvas center. The farthest corner is 32.70dp from the center, inside the 33dp safe radius.

## File Mapping (Android `res/` structure)

All files are placed in this single folder for easy delivery. Copy them into your Android project as follows:

| File | Spec | Target Location |
|---|---|---|
| `ic_launcher.xml` | Adaptive icon (API 26+ / monochrome API 33+) | `res/mipmap-anydpi-v26/ic_launcher.xml` |
| `ic_launcher_round.xml` | Adaptive round icon (API 26+ / monochrome API 33+) | `res/mipmap-anydpi-v26/ic_launcher_round.xml` |
| `ic_launcher_background.xml` | Vector background layer (`108dp × 108dp`, `#1E1E1E`) | `res/drawable/ic_launcher_background.xml` |
| `ic_launcher_foreground.xml` | Vector foreground layer (`108dp × 108dp`, `#FFFFFF`, crisp pixel contours) | `res/drawable/ic_launcher_foreground.xml` |
| `ic_launcher_monochrome.xml` | Vector monochrome layer for Android 13+ themed icons | `res/drawable/ic_launcher_monochrome.xml` |
| `ic_launcher_background.png` | Raster background layer (`432×432`, xxxhdpi, opaque RGB) | `res/drawable-nodpi/` (optional raster alternative) |
| `ic_launcher_foreground.png` | Raster foreground layer (`432×432`, xxxhdpi, transparent RGBA) | `res/drawable-nodpi/` (optional raster alternative) |
| `ic_launcher_monochrome.png` | Raster monochrome layer (`432×432`, xxxhdpi, transparent RGBA) | `res/drawable-nodpi/` (optional raster alternative) |
| `ic_launcher_mdpi_48.png` | Legacy square icon (`48×48`, RGBA) | `res/mipmap-mdpi/ic_launcher.png` |
| `ic_launcher_hdpi_72.png` | Legacy square icon (`72×72`, RGBA) | `res/mipmap-hdpi/ic_launcher.png` |
| `ic_launcher_xhdpi_96.png` | Legacy square icon (`96×96`, RGBA) | `res/mipmap-xhdpi/ic_launcher.png` |
| `ic_launcher_xxhdpi_144.png` | Legacy square icon (`144×144`, RGBA) | `res/mipmap-xxhdpi/ic_launcher.png` |
| `ic_launcher_xxxhdpi_192.png` | Legacy square icon (`192×192`, RGBA) | `res/mipmap-xxxhdpi/ic_launcher.png` |
| `ic_launcher_round_mdpi_48.png` | Legacy round icon (`48×48`, RGBA) | `res/mipmap-mdpi/ic_launcher_round.png` |
| `ic_launcher_round_hdpi_72.png` | Legacy round icon (`72×72`, RGBA) | `res/mipmap-hdpi/ic_launcher_round.png` |
| `ic_launcher_round_xhdpi_96.png` | Legacy round icon (`96×96`, RGBA) | `res/mipmap-xhdpi/ic_launcher_round.png` |
| `ic_launcher_round_xxhdpi_144.png` | Legacy round icon (`144×144`, RGBA) | `res/mipmap-xxhdpi/ic_launcher_round.png` |
| `ic_launcher_round_xxxhdpi_192.png` | Legacy round icon (`192×192`, RGBA) | `res/mipmap-xxxhdpi/ic_launcher_round.png` |
| `play_store_512.png` | Google Play Store icon (`512×512`, opaque 32-bit RGBA, sRGB, no rounded corners) | Google Play Console |
| `pixel_master_54x54.png` | 1:1 logical pixel master (`54×54`, transparent RGBA) | Source reference / editing |
| `preview_masks.png` | Visual preview across masks, safe zone, themed modes, and densities | Inspection only |
