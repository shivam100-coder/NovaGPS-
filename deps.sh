#!/usr/bin/env bash
set -eu
mkdir -p libs
cd libs
google=https://dl.google.com/dl/android/maven2
central=https://repo.maven.apache.org/maven2
get(){
 local base=$1 path=$2 v=$3 ext=$4 n=${2##*/}
 test -s "$n.$ext" || curl -fsSL --retry 3 "$base/$path/$v/$n-$v.$ext" -o "$n.$ext"
}
for dep in play-services-location:21.3.0 play-services-base:18.5.0 play-services-basement:18.4.0 play-services-tasks:18.2.0;do
 get "$google" com/google/android/gms/${dep%:*} ${dep#*:} aar &
done
for dep in core/core:1.2.0 fragment/fragment:1.1.0 activity/activity:1.0.0 lifecycle/lifecycle-runtime:2.1.0 lifecycle/lifecycle-viewmodel:2.1.0 lifecycle/lifecycle-livedata-core:2.1.0 savedstate/savedstate:1.0.0 arch/core/core-runtime:2.1.0 loader/loader:1.0.0 versionedparcelable/versionedparcelable:1.1.0 customview/customview:1.0.0 viewpager/viewpager:1.0.0; do
 get "$google" androidx/${dep%:*} ${dep#*:} aar &
done
for dep in collection/collection:1.1.0 lifecycle/lifecycle-common:2.1.0 arch/core/core-common:2.1.0 annotation/annotation:1.2.0;do
 get "$google" androidx/${dep%:*} ${dep#*:} jar &
done
get "$central" org/jetbrains/kotlin/kotlin-stdlib 1.9.0 jar &
for dep in kotlinx-coroutines-core-jvm kotlinx-coroutines-android;do get "$central" org/jetbrains/kotlinx/$dep 1.7.3 jar & done
wait
sha256sum -c ../../dependencies.sha256
for f in *.aar;do unzip -qo "$f" -d "${f%.aar}";done
