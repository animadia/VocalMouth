chmod +x gradlew
./gradlew compileClientJava -Pminecraft_version=$MC -Pfabric_api_version=$API >/dev/null 2>&1
find ~/.gradle .gradle -name '*.jar' 2>/dev/null | grep -i minecraft | grep -v -E 'fabric-api|voicechat' > jars.txt
CP=$(tr '\n' ':' < jars.txt); echo "JARS:"; cat jars.txt
: > all.txt; for j in $(cat jars.txt); do unzip -Z1 $j | grep '\.class$' >> all.txt; done
echo "--- names"; grep -E '/(InputConstants(\$Type)?|DynamicTexture|[A-Za-z]*GuiGraphics[A-Za-z]*|InventoryScreen|Gui|AbstractTexture|NativeImage|KeyMapping)\.class' all.txt | sort -u
p(){ echo "##### $1"; javap -cp "$CP" "$1" 2>&1 | grep -E "${2:-.}" | head -${3:-60}; }
p net.minecraft.client.Minecraft 'setScreen|Screen screen| gui;|screen\(' 
p net.minecraft.client.gui.Gui 'Screen|screen'
p 'com.mojang.blaze3d.platform.InputConstants' 'KEY_K|class|getKey'
p 'com.mojang.blaze3d.platform.InputConstants$Type'
p net.minecraft.client.KeyMapping 'KeyMapping\('
p net.minecraft.client.gui.screens.Screen 'extract|render|setScreen|onClose|removed|rebuild'
p net.minecraft.client.gui.screens.inventory.InventoryScreen 'static'
p net.minecraft.client.renderer.texture.TextureManager
grep -E 'DynamicTexture|SkinTextureDownloader' all.txt | sort -u
for c in $(grep -E '/DynamicTexture\.class|SkinTextureDownloader\.class' all.txt | sort -u | sed 's/\.class$//;s#/#.#g'); do p $c; done
g=$(grep -E '/GuiGraphicsExtractor\.class|/GuiGraphics\.class' all.txt | head -1 | sed 's/\.class$//;s#/#.#g'); p "$g" ' (fill|text|blit)\('
