TOKIBOOM - UI ASSET PATCH

Install destination for all PNG files:
app/src/main/assets/images/

New assets in this ZIP:
- settings.png          Settings gear icon (from ayarlar.png)
- back_button.png       Back/navigation button (from geri_buton.png)
- play_button.png       Main Play button (from play_buton.png)
- shop.png              Shop treasure chest icon
- health_bar_frame.png  Static health HUD frame with 5 empty heart positions
- heart_full.png        Single active heart; overlay in a heart position
- heart_empty.png       Single inactive heart; overlay in a heart position
- level_stars_frame.png Static wooden banner with 3 empty star positions
- star_gold.png         Single earned/gold star overlay
- star_silver.png       Single inactive/silver star overlay

The two combined source sheets (can.png and seviye_yıldız.png) were split into separate transparent layers so the game can update hearts/stars without separate full-bar images for each state.

Already present in the GitHub repository and intentionally NOT copied/changed:
- 1.png..6.png: exact duplicates of gem_ruby, gem_sapphire, gem_citrine, gem_emerald, gem_amethyst, gem_topaz
- bomb_blue/green/orange/purple/red/yellow.png
- color_bomb.png
- rocket_h_* and rocket_v_* (all six colors)
- logo.png
- background.png is byte-for-byte the same image as the repository's app/src/main/assets/images/back.png

Transparency:
The new icon assets retain their alpha channel. The background image was not included because it is already in the repository; the RGB logo was also omitted as an exact duplicate.
