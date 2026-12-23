#!/usr/bin/env bash
# 以 feature.home 為範本，在 shared 內建立新的 feature package（含測試）。
#
#   ./scripts/new-feature.sh profile
#
# 導航與 DI 的註冊需手動完成（腳本最後會列出要改的地方）。
set -euo pipefail

cd "$(dirname "$0")/.."

NAME="${1:-}"
if [[ ! "$NAME" =~ ^[a-z][a-z0-9]*$ ]]; then
    echo "用法: $0 <feature 名稱，小寫英數字，例如 profile>" >&2
    exit 1
fi

TEMPLATE="home"
TEMPLATE_PASCAL="Home"
PASCAL="$(echo "${NAME:0:1}" | tr '[:lower:]' '[:upper:]')${NAME:1}"

PACKAGE="$(sed -n 's/^app\.namespace=//p' gradle.properties)"
PACKAGE_PATH="$(echo "$PACKAGE" | tr . /)"

STRING_FILES=(shared/src/commonMain/composeResources/values*/strings.xml)
for file in "${STRING_FILES[@]}"; do
    if grep -q "name=\"${NAME}_" "$file"; then
        echo "$file 已經有 ${NAME}_ 開頭的字串" >&2
        exit 1
    fi
done

CREATED=()
for sourceSet in commonMain commonTest; do
    src="shared/src/$sourceSet/kotlin/$PACKAGE_PATH/feature/$TEMPLATE"
    dst="shared/src/$sourceSet/kotlin/$PACKAGE_PATH/feature/$NAME"
    [[ -d "$src" ]] || continue
    if [[ -e "$dst" ]]; then
        echo "$dst 已存在" >&2
        exit 1
    fi
    cp -R "$src" "$dst"
    CREATED+=("$dst")

    # 改檔名：HomeScreen.kt → ProfileScreen.kt
    while IFS= read -r -d '' file; do
        mv "$file" "$(dirname "$file")/$(basename "$file" | sed "s/$TEMPLATE_PASCAL/$PASCAL/")"
    done < <(find "$dst" -type f -name "*$TEMPLATE_PASCAL*" -print0)

    # 改內容：Home → Profile、feature.home → feature.profile、homeEntry → profileEntry、home_title → profile_title …
    find "$dst" -type f -name '*.kt' -print0 | xargs -0 perl -pi -e \
        "s/$TEMPLATE_PASCAL/$PASCAL/g; s/\bfeature\.$TEMPLATE\b/feature.$NAME/g; s/\b${TEMPLATE}(NavKeys|Entry|Module)\b/${NAME}\$1/g; s/\b${TEMPLATE}_/${NAME}_/g"
done

# 多語系：每個 values*/strings.xml 都把 home_ 開頭的字串複製一份成 profile_，文字先填 feature 名稱
for file in "${STRING_FILES[@]}"; do
    perl -0pi -e "
        my @lines = /^\s*<string name=\"${TEMPLATE}_[^\n]*\n/mg;
        s/(<string name=\")${TEMPLATE}_([^\"]+\">)[^<]*/\${1}${NAME}_\${2}$PASCAL/ for @lines;
        s{</resources>}{\"\\n    <!-- $NAME -->\\n\" . join(\"\", @lines) . \"</resources>\"}e;
    " "$file"
    CREATED+=("${file}（新增 ${NAME}_ 字串）")
done

if [[ ${#CREATED[@]} -eq 0 ]]; then
    echo "找不到範本 feature/$TEMPLATE" >&2
    exit 1
fi

printf '已建立：\n'
printf '  %s\n' "${CREATED[@]}"
cat <<MSG

還需要手動接上（都在 shared/src/commonMain/kotlin/$PACKAGE_PATH/ 底下）：
  1. navigation/AppNavigation.kt
       AppNavKeyConfiguration 內加入   ${NAME}NavKeys()
       entryProvider 內加入             ${NAME}Entry(...)，並決定從哪裡 navigate(${PASCAL}Key)
     若它是底部 tab：navigation/TopLevelDestination.kt 加一項（key = ${PASCAL}Key）
  2. di/Koin.kt
       appModules 加入                  ${NAME}Module
  3. commonTest
       navigation/AppNavKeyConfigurationTest.allKeys 加入 ${PASCAL}Key
       di/AppModulesTest 解析 ${PASCAL}ViewModel

範本內容來自 feature.home（列表畫面），請依需求修改 UiState / ViewModel / Screen。
文字在 shared/src/commonMain/composeResources/values*/strings.xml 的 ${NAME}_ 開頭，目前都先填 "$PASCAL"，記得每個語系都要翻譯。
MSG
