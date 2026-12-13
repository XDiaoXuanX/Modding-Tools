#!/bin/bash
# Enkripsi semua file .java di repo ini -> .java.enc (AES-256-CBC, PBKDF2).
# Jalankan dari folder clone repo di Termux:  bash encrypt-java.sh
# Kata sandi HARUS sama persis dengan secret SOURCE_KEY di GitHub.
set -e
if [ ! -f AndroidManifest.xml ]; then
  echo "Jalankan script ini dari folder clone repo (ada AndroidManifest.xml). Batal."
  exit 1
fi
while true; do
  printf "Kata sandi enkripsi (sama dengan secret SOURCE_KEY): "
  read -s KEY; echo
  printf "Ulangi kata sandi: "
  read -s KEY2; echo
  # Buang spasi/CR tak sengaja di ujung (sering dari keyboard HP/tempel)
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
done < <(find . -name '*.java' -not -path './build/*' -not -path './.git/*' -print0)
echo "Selesai: $COUNT file .java dienkripsi menjadi .java.enc"
echo "Lanjut: git add -A && git commit -m 'Encrypt Java sources' && git push"
