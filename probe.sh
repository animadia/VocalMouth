chmod +x gradlew
./gradlew compileClientJava -Pminecraft_version=$MC -Pfabric_api_version=$API >/dev/null 2>&1
find ~/.gradle .gradle -name '*.jar' 2>/dev/null | grep -i minecraft | grep -v -E 'fabric-api|voicechat' > jars.txt
CP=$(tr '\n' ':' < jars.txt)
: > all.txt; for j in $(cat jars.txt); do unzip -Z1 $j | grep '\.class$' >> all.txt; done
p(){ echo "##### $1"; javap -cp "$CP" "$1" 2>&1 | grep -E "${2:-.}" | head -${3:-60}; }
c=net.minecraft.client.gui.screens.social.EntityPortraitWidget
p $c .
javap -c -p -cp "$CP" $c | sed -n '/static void extractEntityInInventory/,/return$/p' | head -150
p net.minecraft.core.ClientAsset\$DownloadedTexture .
