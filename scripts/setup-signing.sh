#!/usr/bin/env bash
# Kendi bilgisayarınızda bir kez çalıştırın: imza anahtarını üretir ve 4 GitHub sırrını ekler.
# Gerekenler: JDK (keytool), GitHub CLI (`gh auth login` yapılmış, repoya yazma yetkisi), openssl.
# Run once on your own computer: creates the signing key and sets the 4 GitHub secrets.
set -euo pipefail

REPO="${1:-ozdek/radyo-turk}"
DIR="${2:-$HOME/dayi-radyo-signing}"
ALIAS="dayi-radyo"

for tool in keytool gh openssl base64; do
  command -v "$tool" >/dev/null || { echo "Eksik araç / missing tool: $tool" >&2; exit 1; }
done
[ ! -e "$DIR/dayi-radyo.jks" ] || { echo "$DIR/dayi-radyo.jks zaten var; üzerine yazılmaz. / already exists, not overwritten." >&2; exit 1; }

mkdir -p "$DIR"; chmod 700 "$DIR"
STORE_PASS=$(openssl rand -base64 24 | tr -d '/+=' | cut -c1-24)
KEY_PASS="$STORE_PASS"   # PKCS12: the key and the store share one password

keytool -genkeypair -keystore "$DIR/dayi-radyo.jks" -storetype PKCS12 -alias "$ALIAS" \
  -keyalg RSA -keysize 4096 -validity 36500 \
  -dname "CN=Dayi Radyo, O=ozdek" -storepass "$STORE_PASS" -keypass "$KEY_PASS"
chmod 600 "$DIR/dayi-radyo.jks"

umask 077
cat > "$DIR/PASSWORDS.txt" <<EOF
Dayı Radyo imza anahtarı / signing key
Dosya / file : dayi-radyo.jks
Alias        : $ALIAS
Şifre / pass : $STORE_PASS
BU İKİ DOSYAYI GÜVENLİ YERE YEDEKLEYİN (parola yöneticisi). Kaybederseniz güncelleme yayınlayamazsınız.
Back up both files somewhere safe. Without them you cannot publish updates.
EOF

base64 -w0 "$DIR/dayi-radyo.jks" 2>/dev/null | gh secret set KEYSTORE_BASE64 --repo "$REPO" \
  || base64 < "$DIR/dayi-radyo.jks" | tr -d '\n' | gh secret set KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$STORE_PASS" | gh secret set KEYSTORE_PASSWORD --repo "$REPO"
printf '%s' "$ALIAS"      | gh secret set KEY_ALIAS --repo "$REPO"
printf '%s' "$KEY_PASS"   | gh secret set KEY_PASSWORD --repo "$REPO"

echo
echo "Tamam: 4 sır $REPO deposuna eklendi. / Done: 4 secrets set on $REPO."
echo "Anahtar ve şifre burada: $DIR  — şimdi yedekleyin! / back it up now!"
