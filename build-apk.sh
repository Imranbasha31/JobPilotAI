#!/bin/bash
# JobPilot AI - Build APK Script

set -e

echo "🚀 Building JobPilot AI APK..."

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_DIR="$PROJECT_DIR/app"

echo -e "${YELLOW}Project directory: $PROJECT_DIR${NC}"

# Check if gradlew exists
if [ ! -f "$PROJECT_DIR/gradlew" ]; then
    echo -e "${RED}Error: gradlew not found. Please run from project root.${NC}"
    exit 1
fi

# Make gradlew executable
chmod +x "$PROJECT_DIR/gradlew"

# Clean previous builds
echo -e "${YELLOW}Cleaning previous builds...${NC}"
cd "$PROJECT_DIR"
./gradlew clean

# Build debug APK
echo -e "${YELLOW}Building Debug APK...${NC}"
./gradlew assembleDebug

# Build release APK (if keystore exists)
if [ -f "$APP_DIR/keystore/release.keystore" ]; then
    echo -e "${YELLOW}Building Release APK...${NC}"
    ./gradlew assembleRelease
else
    echo -e "${YELLOW}Release keystore not found, skipping release build.${NC}"
    echo -e "${YELLOW}To create a release keystore, run:${NC}"
    echo "keytool -genkey -v -keystore $APP_DIR/keystore/release.keystore -alias release -keyalg RSA -keysize 2048 -validity 10000"
fi

# Check output
DEBUG_APK="$APP_DIR/build/outputs/apk/debug/app-debug.apk"
RELEASE_APK="$APP_DIR/build/outputs/apk/release/app-release.apk"

echo -e "${GREEN}Build completed!${NC}"
echo ""

if [ -f "$DEBUG_APK" ]; then
    SIZE=$(du -h "$DEBUG_APK" | cut -f1)
    echo -e "${GREEN}Debug APK: $DEBUG_APK ($SIZE)${NC}"
fi

if [ -f "$RELEASE_APK" ]; then
    SIZE=$(du -h "$RELEASE_APK" | cut -f1)
    echo -e "${GREEN}Release APK: $RELEASE_APK ($SIZE)${NC}"
fi

echo ""
echo -e "${YELLOW}To install on device:${NC}"
echo "adb install -r $DEBUG_APK"
echo ""
echo -e "${YELLOW}To run backend:${NC}"
echo "cd backend && docker-compose up -d"