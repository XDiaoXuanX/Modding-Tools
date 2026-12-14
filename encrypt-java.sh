#!/bin/bash
# Cadangan: enkripsi semua file .java -> .java.enc (AES-256-CBC, PBKDF2).
# Paket utama memakai encrypt-sources.sh (mengenkripsi .java/.xml/.sh/.jar/.c/.pro).
# Jalankan dari folder clone repo struktur app/src/main di Termux.
# Kata sandi HARUS sama persis dengan secret SOURCE_KEY di GitHub.
set -e
if [ ! -f app/src/main/AndroidManifest.xml ] && [ ! -f app/src/main/AndroidManifest.xml.enc ]; then
  echo "Jalankan script ini dari folder clone repo struktur app/src/main. Batal."
  exit 1
fi
LEGACY=""
for legacy in src res assets jni-src stub-src decoy-src prot-stub-src prot-pairip-src prot-obfuscator-src prot-jiagu-src libs test AndroidManifest.xml proguard-rules.pro; do
  if [ -e "$legacy" ] || [ -L "$legacy" ]; then LEGACY="$LEGACY $legacy"; fi
done
if [ -n "$LEGACY" ]; then
  echo "Sisa layout lama masih ada:$LEGACY"
  echo "Jalankan update-repo-modding-tools.sh versi terbaru untuk membersihkannya dengan aman. Batal."
  exit 1
fi
while true; do
  printf "Kata sandi enkripsi (sama dengan secret SOURCE_KEY): "
  read -s KEY; echo
  printf "Ulangi kata sandi: "
  read -s KEY2; echo
  KEY=$(printf '%s' "$KEY" | sed 's/[[:space:]]*$//')
  KEY2=$(printf '%s' "$KEY2" | sed 's/[[:space:]]*$//')
  if [ "$KEY" = "$KEY2" ]; then break; fi
  echo "Kata sandi tidak sama (panjang ketikan 1: ${#KEY}, ketikan 2: ${#KEY2}). Coba lagi, ketik pelan-pelan."
done
if [ ${#KEY} -lt 12 ]; then echo "Kata sandi minimal 12 karakter, batal."; exit 1; fi
COUNT=0
while IFS= read -r -d '' f; do
  openssl enc -aes-256-cbc -pbkdf2 -salt -pass pass:"$KEY" -in "$f" -out "$f.enc"
  rm "$f"
  COUNT=$((COUNT+1))
done < <(find . -name '*.java' -not -path './build/*' -not -path './.git/*' -not -path './.github/*' -not -path './releases-archive/*' -print0)
echo "Selesai: $COUNT file .java dienkripsi menjadi .java.enc"
echo "Lanjut: git add -A && git commit -m 'Encrypt Java sources' && git push"
