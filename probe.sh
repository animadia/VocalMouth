chmod +x gradlew
./gradlew compileClientJava -Pminecraft_version=$MC -Pfabric_api_version=$API >/dev/null 2>&1
find ~/.gradle .gradle -name '*.jar' 2>/dev/null | grep -i minecraft | grep -v -E 'fabric-api|voicechat' > jars.txt
CP=$(tr '\n' ':' < jars.txt)
: > all.txt; for j in $(cat jars.txt); do unzip -Z1 $j | grep '\.class$' >> all.txt; done
p(){ echo "##### $1"; javap -cp "$CP" "$1" 2>&1 | grep -E "${2:-.}" | head -${3:-60}; }
p net.minecraft.client.gui.screens.inventory.InventoryScreen 'public|static|extract'
p net.minecraft.client.gui.GuiGraphicsExtractor 'entity|Entity'
p net.minecraft.client.MouseHandler 'Pos|xpos|ypos'
grep -E 'SkinManager|TextureHandle|/TextureProvider|DynamicTexture|SimpleTexture|ReloadableTexture|/TextureContents|SkinTextureDownloader|GuiEntity|InInventory|PictureInPicture.*Entity|NativeImage' all.txt | sort -u
for c in $(grep -E 'renderer/texture/.*(TextureHandle|SimpleTexture|ReloadableTexture|Dynamic|Static|Skin|TextureContents|ImageTexture)[A-Za-z$]*\.class|resources/SkinManager\.class' all.txt | sort -u | sed 's/\.class$//;s#/#.#g'); do p "$c" . 30; done
javap -c -p -cp "$CP" net.minecraft.client.renderer.texture.SkinTextureDownloader | grep -E 'invoke|new ' | head -60
javap -c -p -cp "$CP" net.minecraft.client.gui.screens.inventory.InventoryScreen | grep -E '^  [a-z].*\(|invoke' | grep -i -E 'entity|static|extract' | head -60
