#!/usr/bin/env bash
# Builds and starts Campus Starter on http://localhost:9080/campus/
#
#   bash run.sh            start (first run creates strong random passwords)
#   bash run.sh --reset    delete the database and the saved passwords first
#
# Needs JDK 21 and Maven (already present in GitHub Codespaces with the supplied devcontainer).
set -euo pipefail
cd "$(dirname "$0")"

SECRETS=.campus-secrets.env          # private, never committed (see .gitignore)
CONFIG_ENV=src/main/liberty/config/server.env

if [ "${1:-}" = "--reset" ]; then
  rm -rf data "$SECRETS" "$CONFIG_ENV"
  echo "Database and saved passwords removed."
fi

if [ ! -f "$SECRETS" ]; then
  # 12 random letters + 2 random digits, so the password always passes the password rule.
  make_password() { printf '%s%02d' "$(head -c 200 /dev/urandom | LC_ALL=C tr -dc 'a-km-zA-HJ-NP-Z' | head -c 12)" "$((RANDOM % 90 + 10))"; }
  {
    echo "CAMPUS_ADMIN_PASSWORD=$(make_password)"
    echo "CAMPUS_DEMO_PASSWORD=$(make_password)"
  } > "$SECRETS"
  chmod 600 "$SECRETS"
fi

# shellcheck disable=SC1090
set -a; . "./$SECRETS"; set +a
mkdir -p data
{ cat "$SECRETS"; echo "CAMPUS_DATA_DIR=$PWD/data"; } > "$CONFIG_ENV"   # Liberty reads this file

echo
echo "=============================================================="
echo " Campus Starter will open at:  http://localhost:9080/campus/"
echo " In Codespaces: open the PORTS tab and tap the globe icon next to 9080."
echo
echo " Headmaster   username: headmaster   password: $CAMPUS_ADMIN_PASSWORD"
echo " Demo accounts (teacher lee, students ana, ben, mei, zoe, lan, omar):"
echo "              password: $CAMPUS_DEMO_PASSWORD"
echo " Teacher 'pat' is a pending sign-up: approve it as the headmaster."
echo " Stop the server with Ctrl+C. Data is kept in the data/ folder."
echo "=============================================================="
echo

exec mvn -B -ntp -DskipTests package liberty:run
