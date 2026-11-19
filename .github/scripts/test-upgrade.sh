#!/usr/bin/env bash
set -euo pipefail
PKG=com.example.mezany

# Let the real v0.11 app initialize its own original database schema.
adb install baseline/app-debug.apk
adb shell am start -n "$PKG/.MainActivity"
# First launch may take longer than a fixed sleep on a cold API 35 emulator.
for attempt in $(seq 1 40); do
    if adb shell run-as "$PKG" test -s databases/mezany_local.db >/dev/null 2>&1; then
        echo "Old APK created its original SQLite database on attempt $attempt"
        break
    fi
    sleep 2
done
if ! adb shell run-as "$PKG" test -s databases/mezany_local.db >/dev/null 2>&1; then
    echo "::error::Old app did not initialize its own database before upgrade"
    adb logcat -d -s AndroidRuntime:E | tail -100 || true
    exit 1
fi
adb shell am force-stop "$PKG"
adb shell run-as "$PKG" ls -l databases
adb exec-out run-as "$PKG" cat databases/mezany_local.db > baseline.db
echo "QA baseline database byte count and first bytes:"
wc -c baseline.db
od -An -tx1 -N64 baseline.db
file baseline.db

# Seed realistic old-version user information without modifying the
# app's shipping database or accessing the user's actual phone.
python3 - <<'PY'
import sqlite3
conn=sqlite3.connect("baseline.db")
assert conn.execute("PRAGMA quick_check").fetchone()[0]=="ok"
required={"foods","meals","presets","recipes","recipe_items",
          "batches","measurements","settings","activity"}
existing={r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='table'")}
assert required<=existing, required-existing
conn.execute(
    "INSERT INTO foods(name,kcal100,protein100,source) VALUES (?,?,?,?)",
    ("QA Upgrade Test Food",166,10,"QA upgrade original user food"))
conn.execute(
    "INSERT INTO meals(date,meal_group,food_name,grams,kcal100,protein100,kcal,protein,source,batch_id,created_ms) "
    "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
    ("2026-11-18","غداء","QA Upgrade Test Food",50,166,10,83,5,"QA user meal",None,1795000000000))
conn.execute(
    "INSERT INTO presets(title,grams,kcal100,protein100,source) VALUES (?,?,?,?,?)",
    ("QA Saved Meal",50,166,10,"QA preset"))
conn.execute(
    "INSERT INTO recipes(title) VALUES (?)", ("QA Family Recipe",))
recipe_id=conn.execute("SELECT id FROM recipes WHERE title='QA Family Recipe'").fetchone()[0]
conn.execute(
    "INSERT INTO recipe_items(recipe_id,name,grams,kcal100,protein100) VALUES (?,?,?,?,?)",
    (recipe_id,"QA Upgrade Test Food",100,166,10))
conn.execute(
    "INSERT INTO measurements(date,weight,body_fat,waist,navel) VALUES (?,?,?,?,?)",
    ("2026-11-17",82.5,27.9,95,99))
conn.execute("INSERT OR REPLACE INTO settings(key,value) VALUES (?,?)",
             ("goal_weight","71"))
conn.execute("INSERT OR REPLACE INTO settings(key,value) VALUES (?,?)",
             ("ui_language","it"))
conn.commit()
assert conn.execute("PRAGMA quick_check").fetchone()[0]=="ok"
conn.close()
PY

# Copy the seeded original-schema database into the old app sandbox.
adb shell -T run-as "$PKG" sh -c 'cat > /data/user/0/com.example.mezany/databases/mezany_local.db' < baseline.db
adb exec-out run-as "$PKG" cat databases/mezany_local.db > before-update.db
cmp baseline.db before-update.db

# CRITICAL: normal in-place Android upgrade, not uninstall/reinstall.
adb install -r candidate/app-debug.apk
adb shell am start -n "$PKG/.MainActivity"
sleep 5
adb shell am force-stop "$PKG"
adb exec-out run-as "$PKG" cat databases/mezany_local.db > after-update.db

python3 - <<'PY'
import sqlite3
conn=sqlite3.connect("after-update.db")
assert conn.execute("PRAGMA quick_check").fetchone()[0]=="ok"
assert conn.execute(
  "SELECT kcal100,protein100 FROM foods WHERE name='QA Upgrade Test Food'"
).fetchone()==(166.0,10.0)
assert conn.execute(
  "SELECT grams,kcal,protein FROM meals WHERE food_name='QA Upgrade Test Food'"
).fetchone()==(50.0,83.0,5.0)
assert conn.execute(
  "SELECT COUNT(*) FROM presets WHERE title='QA Saved Meal'"
).fetchone()[0]==1
assert conn.execute(
  "SELECT COUNT(*) FROM recipes WHERE title='QA Family Recipe'"
).fetchone()[0]==1
assert conn.execute(
  "SELECT COUNT(*) FROM recipe_items WHERE name='QA Upgrade Test Food'"
).fetchone()[0]==1
assert conn.execute(
  "SELECT weight,body_fat,waist,navel FROM measurements WHERE date='2026-11-17'"
).fetchone()==(82.5,27.9,95.0,99.0)
assert conn.execute(
  "SELECT value FROM settings WHERE key='goal_weight'"
).fetchone()[0]=="71"
assert conn.execute(
  "SELECT value FROM settings WHERE key='ui_language'"
).fetchone()[0]=="it"
print("PASS: real signed 0.11 -> 0.12 APK upgrade preserved all seeded user records.")
conn.close()
PY
