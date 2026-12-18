#!/usr/bin/env bash
# Holt ein Let's-Encrypt-Zertifikat per DNS-01-Challenge für einen Namen,
# der nur im lokalen Netz (z. B. Hotspot 10.42.0.1) aufgelöst wird.
# Der Server muss dafür nicht aus dem Internet erreichbar sein.
#
# Aufruf (fragt nach dem INWX-Passwort):
#   ./scripts/get-cert.sh <INWX-Benutzer>
#   INWX_Password=... ./scripts/get-cert.sh <INWX-Benutzer>        # ohne Abfrage
#   INWX_Shared_Secret=... ./scripts/get-cert.sh <INWX-Benutzer>   # bei 2FA (braucht oathtool)
#
# INWX hat keine eigenen API-Keys, die API nutzt Benutzer + Passwort. Empfohlen:
# einen Zusatz-Benutzer bei INWX anlegen, der nur DNS bearbeiten darf.
# acme.sh speichert die Zugangsdaten in ~/.acme.sh/account.conf für die Erneuerung.
#
# Weitere Einstellungen stehen unten im Script:
#   DOMAIN, LOCAL_IP (Hotspot-IP), KEYSTORE_PASS, EMAIL
#
# Ergebnis:
#   config/cert/escape-room.p12  (wird bei jeder Erneuerung durch acme.sh neu erzeugt)
#   /etc/NetworkManager/dnsmasq-shared.d/escape-room.conf (DOMAIN -> LOCAL_IP)
set -euo pipefail

# ---- Einstellungen ----------------------------------------------------------
DOMAIN="hka.ctjr.de"
DNS_API="dns_inwx"
LOCAL_IP="10.42.0.1"              # IP des Rechners im Hotspot
KEYSTORE_PASS="changeit"          # Passwort des PKCS12-Keystores für Spring Boot
EMAIL=""                          # optional: Mail für Ablaufwarnungen von Let's Encrypt
# -----------------------------------------------------------------------------

# INWX-Benutzer als einziger Parameter
if [[ $# -ne 1 ]]; then
  echo "Aufruf: $0 <INWX-Benutzer>" >&2
  exit 1
fi
export INWX_User="$1"

# INWX-Passwort abfragen, falls nicht per INWX_Password gesetzt
if [[ -z "${INWX_Password:-}" ]]; then
  read -rsp "INWX-Passwort für $INWX_User: " INWX_Password
  echo
  [[ -n "$INWX_Password" ]] || { echo "!! Kein Passwort eingegeben" >&2; exit 1; }
fi
export INWX_Password

# Zwei-Faktor-Anmeldung: acme.sh erzeugt den Code mit oathtool
if [[ -n "${INWX_Shared_Secret:-}" ]]; then
  command -v oathtool >/dev/null || { echo "!! Für 2FA wird oathtool benötigt: sudo dnf install oathtool" >&2; exit 1; }
  export INWX_Shared_Secret
fi

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
CERT_DIR="$PROJECT_DIR/config/cert"
ACME="$HOME/.acme.sh/acme.sh"

# 1. acme.sh installieren (einmalig, legt auch den Cronjob für die Erneuerung an)
if [[ ! -x "$ACME" ]]; then
  echo ">> Installiere acme.sh"
  curl -fsSL https://get.acme.sh | sh -s ${EMAIL:+email="$EMAIL"}
fi

# 2. Zertifikat per DNS-01 holen (Let's Encrypt statt Standard-CA ZeroSSL)
echo ">> Hole Zertifikat für $DOMAIN über $DNS_API"
set +e
"$ACME" --issue --server letsencrypt --dns "$DNS_API" -d "$DOMAIN" --keylength ec-384
rc=$?
set -e
# rc 2 = Zertifikat noch gültig, keine Erneuerung nötig
if [[ $rc -ne 0 && $rc -ne 2 ]]; then
  echo "!! Ausstellung fehlgeschlagen (Exit-Code $rc)" >&2
  exit $rc
fi

# 3. Zertifikat ins Projekt kopieren und als PKCS12 für Spring Boot bündeln.
#    acme.sh merkt sich das und wiederholt es bei jeder automatischen Erneuerung.
mkdir -p "$CERT_DIR"
chmod 700 "$CERT_DIR"
"$ACME" --install-cert --ecc -d "$DOMAIN" \
  --key-file       "$CERT_DIR/key.pem" \
  --fullchain-file "$CERT_DIR/fullchain.pem" \
  --reloadcmd "openssl pkcs12 -export -in '$CERT_DIR/fullchain.pem' -inkey '$CERT_DIR/key.pem' -name escape-room -out '$CERT_DIR/escape-room.p12' -passout 'pass:$KEYSTORE_PASS' && chmod 600 '$CERT_DIR/escape-room.p12'"

# 4. Hotspot-DNS: DOMAIN lokal auf LOCAL_IP auflösen
DNSMASQ_DIR=/etc/NetworkManager/dnsmasq-shared.d
if [[ -d /etc/NetworkManager ]]; then
  echo ">> Trage $DOMAIN -> $LOCAL_IP im Hotspot-DNS ein (sudo)"
  sudo mkdir -p "$DNSMASQ_DIR"
  echo "address=/$DOMAIN/$LOCAL_IP" | sudo tee "$DNSMASQ_DIR/escape-room.conf" >/dev/null
  echo "   Hotspot neu starten, damit es wirkt: nmcli connection down <Hotspot> && nmcli connection up <Hotspot>"
fi

# Der Server selbst fragt nicht den Hotspot-DNS, dafür ist ein hosts-Eintrag nötig
if ! grep -qE "^[^#]*[[:space:]]$DOMAIN([[:space:]]|\$)" /etc/hosts; then
  echo "   Damit $DOMAIN auch auf diesem Rechner auflöst, einmalig ausführen:"
  echo "   echo '$LOCAL_IP $DOMAIN' | sudo tee -a /etc/hosts"
fi

cat <<EOF

Fertig. Keystore: $CERT_DIR/escape-room.p12

Spring Boot starten mit:
  mvn spring-boot:run -Dspring-boot.run.arguments="\\
    --server.port=8443 \\
    --server.ssl.key-store=file:config/cert/escape-room.p12 \\
    --server.ssl.key-store-type=PKCS12 \\
    --server.ssl.key-store-password=$KEYSTORE_PASS"

Aufruf im Hotspot: https://$DOMAIN:8443
EOF
