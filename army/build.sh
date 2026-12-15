#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC_DIR="$ROOT_DIR/src"
BIN_DIR="$ROOT_DIR/bin"
DIST_DIR="$ROOT_DIR/dist"

find_robocode_jar() {
    local candidates=(
        "${ROBOCODE_JAR:-}"
        "$ROOT_DIR/libs/robocode.jar"
        "${ROBOCODE_HOME:-}/libs/robocode.jar"
        "$HOME/robocode/libs/robocode.jar"
        "/var/lib/flatpak/app/org.robocode.Robocode/current/active/files/share/robocode/libs/robocode.jar"
        "/usr/share/robocode/libs/robocode.jar"
        "/opt/robocode/libs/robocode.jar"
    )
    for jar in "${candidates[@]}"; do
        if [[ -n "$jar" && -f "$jar" ]]; then
            echo "$jar"
            return 0
        fi
    done
    for jar in "$HOME"/robocode*/libs/robocode.jar; do
        if [[ -f "$jar" ]]; then
            echo "$jar"
            return 0
        fi
    done
    return 1
}

ROBOCODE_JAR_PATH="$(find_robocode_jar || true)"
if [[ -z "$ROBOCODE_JAR_PATH" ]]; then
    echo "ERROR: Could not find robocode.jar."
    echo "Copy robocode.jar to $ROOT_DIR/libs/robocode.jar or run:"
    echo "  ROBOCODE_JAR=/path/to/robocode/libs/robocode.jar ./build.sh"
    exit 1
fi

echo "Using robocode.jar: $ROBOCODE_JAR_PATH"
rm -rf "$BIN_DIR"
mkdir -p "$BIN_DIR"

mapfile -t JAVA_FILES < <(find "$SRC_DIR" -name '*.java' | sort)
javac --release 8 -cp "$ROBOCODE_JAR_PATH" -d "$BIN_DIR" "${JAVA_FILES[@]}"

# Copy .team and .properties files into bin preserving package structure
while IFS= read -r -d '' meta_file; do
    rel_path="${meta_file#"$SRC_DIR/"}"
    mkdir -p "$BIN_DIR/$(dirname "$rel_path")"
    cp "$meta_file" "$BIN_DIR/$rel_path"
done < <(find "$SRC_DIR" \( -name '*.team' -o -name '*.properties' \) -print0)

echo "Compiled ${#JAVA_FILES[@]} Java files into $BIN_DIR"

# Run core math & serialization unit tests
java -cp "$BIN_DIR:$ROBOCODE_JAR_PATH" army.test.CoreMathTest

# Compile host-side RobocodeEngine tools (ReplayCapture, KingOfTheHillRunner)
if [[ -d "$ROOT_DIR/tools" ]]; then
    TOOLS_BIN="$ROOT_DIR/bin-tools"
    rm -rf "$TOOLS_BIN"
    mkdir -p "$TOOLS_BIN"
    mapfile -t TOOL_FILES < <(find "$ROOT_DIR/tools" -name '*.java' | sort)
    if [[ ${#TOOL_FILES[@]} -gt 0 ]]; then
        javac --release 8 -cp "$ROBOCODE_JAR_PATH" -d "$TOOLS_BIN" "${TOOL_FILES[@]}"
        echo "Compiled ${#TOOL_FILES[@]} host tool(s) into $TOOLS_BIN"
    fi
fi

# Package distributable jar
mkdir -p "$DIST_DIR"
jar cf "$DIST_DIR/army-tanks.jar" -C "$BIN_DIR" .
echo "Packaged $DIST_DIR/army-tanks.jar"

if [[ "${1:-}" == "--deploy" ]]; then
    ROBOCODE_ROOT="${ROBOCODE_DEPLOY_HOME:-}"
    if [[ -z "$ROBOCODE_ROOT" && -d "$HOME/.var/app/org.robocode.Robocode/data/robots" ]]; then
        ROBOCODE_ROOT="$HOME/.var/app/org.robocode.Robocode/data"
    fi
    if [[ -z "$ROBOCODE_ROOT" ]]; then
        for dir in "$HOME"/robocode*; do
            if [[ -d "$dir/robots" ]]; then
                ROBOCODE_ROOT="$dir"
                break
            fi
        done
    fi
    if [[ -n "$ROBOCODE_ROOT" && -d "$ROBOCODE_ROOT/robots" ]]; then
        rm -rf "$ROBOCODE_ROOT/robots/army" "$ROBOCODE_ROOT/robots/army-tanks.jar" "$ROBOCODE_ROOT/robots/robot.database"
        mkdir -p "$ROBOCODE_ROOT/robots/army"
        for pkg in "$BIN_DIR/army/"*; do
            if [[ -d "$pkg" && "$(basename "$pkg")" != "test" ]]; then
                cp -r "$pkg" "$ROBOCODE_ROOT/robots/army/"
            fi
        done
        if [[ -d "$ROBOCODE_ROOT/battles" && -d "$ROOT_DIR/battles" ]]; then
            cp "$ROOT_DIR/battles/"*.battle "$ROBOCODE_ROOT/battles/"
        fi
        echo "Deployed army tanks and battles to $ROBOCODE_ROOT"
    else
        echo "Could not locate Robocode robots/ folder (set ROBOCODE_DEPLOY_HOME=/path/to/robocode)"
    fi
fi
