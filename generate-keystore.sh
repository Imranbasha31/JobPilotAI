#!/bin/bash
# Generate Release Keystore for JobPilot AI

set -e

KEYSTORE_DIR="app/keystore"
KEYSTORE_FILE="$KEYSTORE_DIR/release.keystore"
ALIAS="release"
KEY_ALG="RSA"
KEY_SIZE=2048
VALIDITY=10000

echo "🔐 Generating release keystore for JobPilot AI..."

# Create keystore directory
mkdir -p "$KEYSTORE_DIR"

# Check if keystore already exists
if [ -f "$KEYSTORE_FILE" ]; then
    echo "⚠️  Keystore already exists at $KEYSTORE_FILE"
    read -p "Overwrite? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        echo "Cancelled."
        exit 0
    fi
fi

# Prompt for keystore details
read -p "Keystore password: " -s STORE_PASS
echo
read -p "Confirm keystore password: " -s STORE_PASS_CONFIRM
echo

if [ "$STORE_PASS" != "$STORE_PASS_CONFIRM" ]; then
    echo "❌ Passwords don't match!"
    exit 1
fi

read -p "Key password (can be same as keystore): " -s KEY_PASS
echo
read -p "Confirm key password: " -s KEY_PASS_CONFIRM
echo

if [ "$KEY_PASS" != "$KEY_PASS_CONFIRM" ]; then
    echo "❌ Passwords don't match!"
    exit 1
fi

# Prompt for certificate details
read -p "Your name (CN): " CN
read -p "Organizational Unit (OU): " OU
read -p "Organization (O): " O
read -p "City/Locality (L): " L
read -p "State/Province (ST): " ST
read -p "Country Code (C) [US]: " C
C=${C:-US}

# Generate keystore
echo "Generating keystore..."
keytool -genkey \
    -v \
    -keystore "$KEYSTORE_FILE" \
    -alias "$ALIAS" \
    -keyalg "$KEY_ALG" \
    -keysize "$KEY_SIZE" \
    -validity "$VALIDITY" \
    -storepass "$STORE_PASS" \
    -keypass "$KEY_PASS" \
    -dname "CN=$CN, OU=$OU, O=$O, L=$L, ST=$ST, C=$C" \
    -deststoretype pkcs12

echo ""
echo "✅ Keystore generated at: $KEYSTORE_FILE"
echo ""
echo "📝 Add these to your local.properties (DO NOT COMMIT):"
echo "RELEASE_STORE_FILE=keystore/release.keystore"
echo "RELEASE_STORE_PASSWORD=$STORE_PASS"
echo "RELEASE_KEY_ALIAS=$ALIAS"
echo "RELEASE_KEY_PASSWORD=$KEY_PASS"
echo ""
echo "⚠️  IMPORTANT: Backup this keystore securely! You cannot update the app on Play Store without it."