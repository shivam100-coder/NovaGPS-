#!/usr/bin/env bash
set -eu
B=${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}
A=${ANDROID_JAR:-$ANDROID_HOME/platforms/android-36/android.jar}
mkdir -p out
rm -rf out/classes out/assets
mkdir -p out/classes
cp -r assets out/
cd out
test -f leaflet.tgz || curl -fsSL https://registry.npmjs.org/leaflet/-/leaflet-1.9.4.tgz -o leaflet.tgz
echo '84c65a256e50657896f54c33bd857b6849ebe94c817803be818bf32a3dde0b77  leaflet.tgz' | sha256sum -c -
tar xf leaflet.tgz
cp package/dist/leaflet.{js,css} package/LICENSE assets/
"$B/aapt2" compile --dir ../res -o res.zip
"$B/aapt2" link -I "$A" --manifest ../AndroidManifest.xml -A assets -o base.apk res.zip
if [[ -n "${ECJ:-}" ]];then
 java -jar "$ECJ" -8 -nowarn -classpath "$A" -d classes ../src/*.java
else
 javac -encoding UTF-8 -source 8 -target 8 -classpath "$A" -d classes ../src/*.java
fi
"$B/d8" --min-api 26 --lib "$A" $(find classes -name '*.class')
zip -q base.apk classes.dex
"$B/zipalign" -f 4 base.apk aligned.apk
test -f local.jks || keytool -genkeypair -keystore local.jks -storepass android -alias nova -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=NovaGPS Test'
"$B/apksigner" sign --ks local.jks --ks-pass pass:android --out NovaGPS.apk aligned.apk
"$B/apksigner" verify --verbose NovaGPS.apk
