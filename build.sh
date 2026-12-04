#!/usr/bin/env bash
# One-command build for Botanical Machinery: Reborn.
#
# Same rationale as ../ForbiddenMagicReborn/build.sh: plain `gradle build` is
# unreliable here because JAVA_HOME is a JRE, `javac` on PATH is too new for
# ForgeGradle 3, and the project path contains CJK characters (gradle.properties
# is decoded as ISO-8859-1, so a JDK path cannot be stored there).
#
# Usage:
#   ./build.sh                 full build, jar lands in build/libs/
#   ./build.sh compileJava     fast compile-only feedback
#   RESET=1 ./build.sh         stop stale daemons first (use if it hangs)

set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT" || exit 1

ZULU="$ROOT/../build-tools/zulu8.78.0.19-ca-jdk8.0.412-win_x64"
GRADLE_BIN="${GRADLE_BIN:-$HOME/.gradle/wrapper/dists/gradle-4.10.3-bin/31t79e2qsceia4mkbojplrgx/gradle-4.10.3/bin/gradle}"

die() {
    printf '\n[build] ERROR: %s\n' "$*" >&2
    exit 1
}

[ -d "$ZULU" ] || die "JDK 8 not found at $ZULU"
[ -f "$ZULU/bin/javac.exe" ] || die "$ZULU is not a JDK (no bin/javac.exe)"
[ -f "$GRADLE_BIN" ] || die "Gradle 4.10.3 launcher not found: $GRADLE_BIN (override with GRADLE_BIN=...)"

export JAVA_HOME="$ZULU"
export PATH="$JAVA_HOME/bin:$PATH"

JVMARGS="-Xmx2G -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8 -Duser.language=en -Duser.country=US"

if [ "$#" -gt 0 ]; then
    TASKS=("$@")
else
    TASKS=(build)
fi

if [ "${RESET:-0}" = "1" ]; then
    printf '[build] stopping existing daemons\n'
    "$GRADLE_BIN" --stop >/dev/null 2>&1
fi

printf '[build] jdk    : %s\n' "$JAVA_HOME"
printf '[build] gradle : %s\n' "$GRADLE_BIN"
printf '[build] tasks  : %s\n\n' "${TASKS[*]}"

"$GRADLE_BIN" "${TASKS[@]}" --offline --console=plain \
    -Dorg.gradle.java.home="$JAVA_HOME" \
    -Dorg.gradle.jvmargs="$JVMARGS"
STATUS=$?

if [ "$STATUS" -ne 0 ]; then
    printf '\n[build] FAILED (exit %s)\n' "$STATUS" >&2
    printf '[build] If the log ends with "Could not dispatch a message to the daemon",\n' >&2
    printf '        the cached daemon is stale: run  RESET=1 ./build.sh\n' >&2
    exit "$STATUS"
fi

JAR="$(ls -t build/libs/*.jar 2>/dev/null | head -1)"
if [ -n "${JAR:-}" ]; then
    printf '[build] OK     %s\n' "$JAR"
    printf '[build]        %s bytes   sha256:%s\n' "$(stat -c %s "$JAR")" "$(sha256sum "$JAR" | cut -c1-16)"
fi

# --- deploy -----------------------------------------------------------------
# Required by the project owner: every successful build drops the jar into the
# client, the server and the local build_mod folder. Three copies, no questions.
#
# Old versions of THIS mod are removed from those folders first — two jars of the
# same modid in one mods folder make FML abort with "Duplicate mod". Only files
# matching BotanicalMachineryReborn-*.jar are touched, nothing else.
#
#   SKIP_DEPLOY=1 ./build.sh     build without copying
#   DEPLOY_DIRS="a b" ./build.sh override the target list
if [ -n "${JAR:-}" ] && [ "${SKIP_DEPLOY:-0}" != "1" ]; then
    if [ -n "${DEPLOY_DIRS:-}" ]; then
        # shellcheck disable=SC2206
        TARGETS=(${DEPLOY_DIRS})
    else
        TARGETS=(
            "$HOME/Desktop/梦世界客户端V1.0.0/.minecraft/versions/测试版/mods"
            "$HOME/Desktop/server/mods"
            "$HOME/Desktop/神秘时代/build_mod"
        )
    fi

    JAR_NAME="$(basename "$JAR")"
    DEPLOY_FAILED=0

    for target in "${TARGETS[@]}"; do
        if [ ! -d "$target" ]; then
            printf '[deploy] MISSING  %s (目录不存在，跳过)\n' "$target" >&2
            DEPLOY_FAILED=1
            continue
        fi

        for stale in "$target"/BotanicalMachineryReborn-*.jar; do
            [ -e "$stale" ] || continue
            [ "$(basename "$stale")" = "$JAR_NAME" ] && continue
            rm -f -- "$stale" && printf '[deploy] removed  %s (旧版本)\n' "$(basename "$stale")"
        done

        if cp -f -- "$JAR" "$target/$JAR_NAME"; then
            printf '[deploy] copied   %s -> %s\n' "$JAR_NAME" "$target"
        else
            printf '[deploy] FAILED   %s\n' "$target" >&2
            DEPLOY_FAILED=1
        fi
    done

    [ "$DEPLOY_FAILED" = "0" ] || exit 1
fi

