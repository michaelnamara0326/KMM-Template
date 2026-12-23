#!/usr/bin/env bash
# 就地替換 package / applicationId / iOS bundle id / App 名稱。
# 開新專案請用 new-project.sh（問答式，會呼叫這支腳本）。
#
#   ./scripts/rename-project.sh com.acme.myapp MyApp
#
# - package 會成為 Android applicationId、iOS bundle id、shared namespace 與 BuildKonfig 的根
# - App 名稱用於 rootProject.name、Android app_name、iOS PRODUCT_NAME（只能英數字）
set -euo pipefail

cd "$(dirname "$0")/.."

NEW_PACKAGE="${1:-}"
NEW_APP_NAME="${2:-}"

if [[ ! "$NEW_PACKAGE" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]] || [[ ! "$NEW_APP_NAME" =~ ^[A-Za-z][A-Za-z0-9]*$ ]]; then
    echo "用法: $0 <package，例如 com.acme.myapp> <AppName，只能英數字>" >&2
    exit 1
fi

OLD_PACKAGE="$(sed -n 's/^app\.namespace=//p' gradle.properties)"
OLD_APP_NAME="$(sed -n 's/^rootProject\.name = "\(.*\)"/\1/p' settings.gradle.kts)"

if [[ -z "$OLD_PACKAGE" || -z "$OLD_APP_NAME" ]]; then
    echo "讀不到目前的 app.namespace 或 rootProject.name" >&2
    exit 1
fi

echo "package : $OLD_PACKAGE → $NEW_PACKAGE"
echo "App 名稱: $OLD_APP_NAME → $NEW_APP_NAME"

OLD_PATH="$(echo "$OLD_PACKAGE" | tr . /)"
NEW_PATH="$(echo "$NEW_PACKAGE" | tr . /)"

# 1. 替換文字內容（只處理版控中的文字檔，排除 build 產物）
FILES=()
while IFS= read -r -d '' file; do
    FILES+=("$file")
done < <(git ls-files -z --cached --others --exclude-standard -- \
    '*.kt' '*.kts' '*.properties' '*.xml' '*.xcconfig' '*.swift' '*.pbxproj' '*.toml' '*.md' '*.plist' '*.sh')

OLD_PACKAGE_RE="${OLD_PACKAGE//./\\.}"
for file in "${FILES[@]}"; do
    [[ -f "$file" ]] || continue
    [[ "$file" == "scripts/rename-project.sh" ]] && continue
    perl -pi -e "s/\Q$OLD_PACKAGE\E/$NEW_PACKAGE/g; s/\b\Q$OLD_APP_NAME\E\b/$NEW_APP_NAME/g" "$file"
done

# 2. 搬移 source 目錄：.../kotlin/<old path> → .../kotlin/<new path>
#    先收集再搬；經由暫存目錄搬移，新 package 是舊 package 的子路徑時也能正確處理
DIRS=()
while IFS= read -r -d '' dir; do
    DIRS+=("$dir")
done < <(find . \( -name build -o -name .gradle -o -name .git -o -name .kotlin \) -prune \
    -o -type d -path "*/kotlin/$OLD_PATH" -print0)

for dir in "${DIRS[@]}"; do
    base="${dir%/$OLD_PATH}"
    tmp="$base/.rename-tmp"
    mv "$dir" "$tmp"
    find "$base" -mindepth 1 -type d -empty -not -path "$tmp*" -delete 2>/dev/null || true
    mkdir -p "$(dirname "$base/$NEW_PATH")"
    mv "$tmp" "$base/$NEW_PATH"
done

echo
echo "完成。建議接著："
echo "  1. ./gradlew clean :androidApp:assembleDebug"
echo "  2. 在 Xcode 設定 TEAM_ID（iosApp/Configuration/Config.xcconfig）"
echo "  3. 更新 README.md 的專案說明"
