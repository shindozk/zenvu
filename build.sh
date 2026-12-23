#!/bin/sh
# Build do Zenvu: aapt2 + kotlinc + javac + d8 + zipalign + apksigner (sem Gradle).
# UI em Kotlin (java/.../ui/*.kt), núcleo em Java.
set -e
cd "$(dirname "$0")"

ANDROID_JAR=/root/android-sdk/android-36/android.jar
KEYSTORE=/root/.buddy/keys/apps.jks
KS_PASS=$(cat /root/.buddy/keys/password)
KS_ALIAS=apps
KOTLINC=/opt/kotlin/kotlinc/bin/kotlinc
KOTLIN_STDLIB=/opt/kotlin/kotlinc/lib/kotlin-stdlib.jar

rm -rf build/gen build/classes build/kclasses build/dex build/res.zip \
       build/base.apk build/aligned.apk build/unsigned.apk
mkdir -p build/gen build/classes build/kclasses build/dex

# Versão (app.properties)
VERSION_CODE=$(sed -n 's/^versionCode=//p' app.properties)
VERSION_NAME=$(sed -n 's/^versionName=//p' app.properties)

# 1. Recursos
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/base.apk -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
    --min-sdk-version 26 --target-sdk-version 36 \
    --java build/gen \
    build/res.zip

find java build/gen -name '*.java' > build/sources.txt
find java -name '*.kt' > build/kotlin-sources.txt

# 2. Kotlin (UI) -> .class, enxergando os fontes Java para resolver referências
JAVA_OPTS="-Xmx1024m" "$KOTLINC" @build/kotlin-sources.txt @build/sources.txt \
    -classpath "$ANDROID_JAR" -jvm-target 17 -nowarn \
    -d build/kclasses > build/kotlinc.log 2>&1 || { cat build/kotlinc.log; exit 1; }

# 3. Java -> .class, com as classes Kotlin no classpath
javac -source 17 -target 17 -encoding UTF-8 \
    -classpath "$ANDROID_JAR:build/kclasses" \
    -d build/classes \
    @build/sources.txt > build/javac.log 2>&1 || { cat build/javac.log; exit 1; }

# 4. .class -> dex (Java + Kotlin + stdlib)
find build/classes build/kclasses -name '*.class' > build/classes.txt
d8 --lib "$ANDROID_JAR" --min-api 26 \
    --output build/dex @build/classes.txt "$KOTLIN_STDLIB"

# 5. Empacota
cp build/base.apk build/unsigned.apk
cd build/dex && jar uf ../unsigned.apk classes.dex && cd ../..
zipalign -f 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" \
    --ks-key-alias "$KS_ALIAS" --out build/app.apk build/aligned.apk

echo "OK: build/app.apk"
