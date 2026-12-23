#!/usr/bin/env bash
# 問答式開新專案：逐項詢問設定，再把模板複製到新資料夾，改好名稱與設定檔。
#
#   ./scripts/new-project.sh
#
# - 確認之前不會寫入任何檔案，也不會修改模板本身
# - 目標可以是新資料夾，或剛 clone 下來、只有 .git 的空 repo
# - 複製的是模板最新的 commit，不含未 commit 的修改
# - 不會 commit 或 push
set -euo pipefail

START_DIR="$(pwd -P)"
cd "$(dirname "$0")/.."
ROOT="$(pwd -P)"

# ── 輸出與輸入 ─────────────────────────────────────────────────────────────
if [[ -t 1 && -z "${NO_COLOR:-}" ]]; then
    BOLD=$'\033[1m' DIM=$'\033[2m' RED=$'\033[31m' GREEN=$'\033[32m' YELLOW=$'\033[33m' CYAN=$'\033[36m' RESET=$'\033[0m'
else
    BOLD="" DIM="" RED="" GREEN="" YELLOW="" CYAN="" RESET=""
fi

die() { printf '%s\n' "${RED}$1${RESET}" >&2; exit 1; }
warn() { printf '%s\n' "${YELLOW}$1${RESET}"; }
question() { printf '\n%s\n' "${BOLD}${CYAN}$1${RESET}"; [[ -z "${2:-}" ]] || printf '%s\n' "${DIM}$2${RESET}"; }

# 讀一行到 REPLY，直接按 Enter 時使用預設值
read_reply() {
    local default="${1:-}"
    [[ -z "$default" ]] || printf '預設：%s\n' "$default"
    IFS= read -e -r -p "> " REPLY || die "輸入中斷，沒有建立專案。"
    REPLY="${REPLY:-$default}"
}

# ask <預設值> <regex> <格式錯誤時的說明>：問到格式正確為止，結果在 REPLY
ask() {
    while true; do
        read_reply "$1"
        [[ "$REPLY" =~ $2 ]] && return
        warn "$3"
    done
}

# set_value <檔案> <key> <value>：替換 key=value 的值
set_value() {
    grep -q "^$2=" "$1" || die "$1 裡找不到 $2"
    KEY="$2" VALUE="$3" perl -pi -e 's/^\Q$ENV{KEY}\E=.*/$ENV{KEY}=$ENV{VALUE}/' "$1"
}

# ── 偵測 ───────────────────────────────────────────────────────────────────
# 從鑰匙圈裡未過期的簽章憑證列出開發者團隊，每行「Team ID<tab>名稱」。
# Team ID 是憑證的 organizationalUnitName，不是憑證名稱括號裡的那串。
find_teams() {
    command -v security >/dev/null && command -v openssl >/dev/null || return 0
    local name line pem=""
    for name in "Apple Development" "Apple Distribution"; do
        while IFS= read -r line; do
            pem+="$line"$'\n'
            [[ "$line" == *"END CERTIFICATE"* ]] || continue
            if openssl x509 -noout -checkend 0 <<<"$pem" >/dev/null 2>&1; then
                openssl x509 -noout -subject -nameopt multiline,utf8,-esc_msb <<<"$pem" | awk -F' = ' '
                    /organizationalUnitName/ { id = $2 }
                    /organizationName/ { org = $2 }
                    END { if (length(id) == 10) print id "\t" org }'
            fi
            pem=""
        done < <(security find-certificate -a -c "$name" -p 2>/dev/null)
    done | sort -u
}

find_android_sdk() {
    local dir
    for dir in "$(sed -n 's/^sdk\.dir=//p' local.properties 2>/dev/null)" "${ANDROID_HOME:-}" \
        "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
        if [[ -n "$dir" && -d "$dir" ]]; then
            printf '%s\n' "$dir"
            return
        fi
    done
}

# 把輸入轉成絕對路徑放進 TARGET；不能使用時顯示原因並回傳 1
resolve_target() {
    local path="$1" parent
    case "$path" in
        "~") path="$HOME" ;;
        "~/"*) path="$HOME/${path#"~/"}" ;;
        /*) ;;
        *) path="$START_DIR/$path" ;;
    esac

    if [[ -d "$path" ]]; then
        TARGET="$(cd "$path" && pwd -P)"
    elif [[ -e "$path" ]]; then
        warn "${path} 是檔案，不是資料夾"
        return 1
    elif parent="$(cd "$(dirname "$path")" 2>/dev/null && pwd -P)"; then
        TARGET="$parent/$(basename "$path")"
    else
        warn "上層資料夾不存在：$(dirname "$path")"
        return 1
    fi

    if [[ "$TARGET/" == "$ROOT/"* ]]; then
        warn "不能建立在模板裡面"
        return 1
    fi
    [[ -d "$TARGET" ]] || return 0
    if [[ -n "$(ls -A "$TARGET" | grep -vx -e '.git' -e '.DS_Store' || true)" ]]; then
        warn "${TARGET} 裡已經有檔案，請換一個資料夾"
        return 1
    fi
    if [[ -e "$TARGET/.git" ]] && git -C "$TARGET" rev-parse -q --verify HEAD >/dev/null 2>&1; then
        warn "${TARGET} 的 repo 已經有 commit，請換一個資料夾"
        return 1
    fi
}

# ── 問答 ───────────────────────────────────────────────────────────────────
git rev-parse -q --verify HEAD >/dev/null 2>&1 || die "模板必須是 git repo，而且至少有一個 commit。"
TEMPLATE_PACKAGE="$(sed -n 's/^app\.namespace=//p' gradle.properties)"

printf '%s\n' "${BOLD}開新專案${RESET}"
printf '%s\n' "直接按 Enter 會使用預設值。最後確認之前不會寫入任何檔案，隨時可以按 Ctrl+C 離開。"
[[ -z "$(git status --porcelain)" ]] || warn "注意：模板有未 commit 的修改，這些修改不會帶到新專案。"

question "1/7 App 名稱" "只能用英文和數字，例如 MyApp。會是手機上顯示的名稱，之後可以改。"
ask "" '^[A-Za-z][A-Za-z0-9]*$' "只能用英文和數字，而且要以英文開頭"
APP_NAME="$REPLY"

question "2/7 要建立在哪裡" "新資料夾，或只有 .git 的空 repo。"
while true; do
    read_reply "$(dirname "$ROOT")/$APP_NAME"
    resolve_target "$REPLY" && break
done

question "3/7 Package" "同時是 Android 的 applicationId，上架後就不能改。"
ask "${TEMPLATE_PACKAGE%.*}.$(printf '%s' "$APP_NAME" | tr '[:upper:]' '[:lower:]')" \
    '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$' "格式要像 com.acme.myapp：小寫英文、數字、底線，至少兩段"
PACKAGE="$REPLY"

question "4/7 iOS bundle id" "通常和 package 一樣，上架後就不能改。"
ask "$(printf '%s' "$PACKAGE" | tr '_' '-')" \
    '^[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+$' "格式要像 com.acme.myapp：英文、數字、連字號（不能用底線），至少兩段"
BUNDLE_ID="$REPLY"

TEAMS=()
while IFS= read -r team; do
    TEAMS+=("$team")
done < <(find_teams)

question "5/7 iOS 開發者團隊（TEAM_ID）" "實機執行和上架時簽章用，只跑模擬器可以先跳過。"
printf '  0) 先跳過\n'
for ((i = 0; i < ${#TEAMS[@]}; i++)); do
    printf '  %d) %s  %s\n' "$((i + 1))" "${TEAMS[$i]%%$'\t'*}" "${TEAMS[$i]#*$'\t'}"
done
if [[ ${#TEAMS[@]} -eq 0 ]]; then
    printf '%s\n' "${DIM}這台電腦沒有找到簽章憑證。Team ID 可以在 developer.apple.com/account 的 Membership details 查到。${RESET}"
fi
printf '輸入編號，或直接輸入 10 碼的 Team ID\n'
while true; do
    read_reply "0"
    if [[ "$REPLY" == "0" ]]; then
        TEAM_ID=""
        break
    elif [[ "$REPLY" =~ ^[1-9][0-9]?$ ]] && ((REPLY <= ${#TEAMS[@]})); then
        TEAM_ID="${TEAMS[$((REPLY - 1))]%%$'\t'*}"
        break
    elif [[ "$REPLY" =~ ^[A-Z0-9]{10}$ ]]; then
        TEAM_ID="$REPLY"
        break
    fi
    warn "請輸入清單上的編號，或 10 碼的 Team ID（大寫英文和數字）"
done

question "6/7 後端網址（BASE_URL）" "還沒有後端就按 Enter，App 會先用示範資料。"
ask "https://example.com/" '^https?://[^[:space:]]+$' "要以 http:// 或 https:// 開頭"
BASE_URL="${REPLY%/}/"

question "7/7 API key（API_KEY）" "輸入時不會顯示，沒有就按 Enter。只會存在不進版控的 secrets.properties。"
IFS= read -r -s -p "> " API_KEY || die "輸入中斷，沒有建立專案。"
printf '\n'

ANDROID_SDK="$(find_android_sdk)"

# ── 確認 ───────────────────────────────────────────────────────────────────
printf '\n%s\n' "${BOLD}確認設定${RESET}"
printf '  App 名稱       %s\n' "$APP_NAME"
printf '  位置           %s\n' "$TARGET"
printf '  Package        %s\n' "$PACKAGE"
printf '  iOS bundle id  %s\n' "$BUNDLE_ID"
printf '  TEAM_ID        %s\n' "${TEAM_ID:-（跳過）}"
printf '  BASE_URL       %s\n' "$BASE_URL"
printf '  API_KEY        %s\n' "$([[ -n "$API_KEY" ]] && echo "已輸入（${#API_KEY} 個字元）" || echo "（空白）")"
printf '  Android SDK    %s\n' "${ANDROID_SDK:-（沒有找到，用 Android Studio 開啟專案時會自動設定）}"

question "要建立嗎？(y/n)"
ask "y" '^[YyNn]$' "請輸入 y 或 n"
[[ "$REPLY" =~ ^[Yy]$ ]] || { echo "已取消，沒有寫入任何檔案。"; exit 0; }

# ── 建立 ───────────────────────────────────────────────────────────────────
trap '[[ $? -eq 0 ]] || printf "%s\n" "${RED}建立到一半失敗。請清掉 ${TARGET} 裡的檔案（保留 .git）後重試。${RESET}" >&2' EXIT

mkdir -p "$TARGET"
if [[ ! -e "$TARGET/.git" ]]; then
    git init -q "$TARGET"
    git -C "$TARGET" symbolic-ref HEAD refs/heads/main
fi
git archive --format=tar HEAD | tar -x -C "$TARGET"

cd "$TARGET"
./scripts/rename-project.sh "$PACKAGE" "$APP_NAME" >/dev/null

set_value iosApp/Configuration/Config.xcconfig PRODUCT_BUNDLE_IDENTIFIER "$BUNDLE_ID"
set_value iosApp/Configuration/Config.xcconfig TEAM_ID "$TEAM_ID"

cp secrets.properties.example secrets.properties
set_value secrets.properties BASE_URL "$BASE_URL"
set_value secrets.properties API_KEY "${API_KEY//\\/\\\\}"   # .properties 的反斜線要跳脫

[[ -z "$ANDROID_SDK" ]] || printf 'sdk.dir=%s\n' "$ANDROID_SDK" > local.properties

trap - EXIT
printf '\n%s\n' "${GREEN}${BOLD}已建立 ${APP_NAME}：${TARGET}${RESET}"

question "現在要編譯 Android debug 版，確認環境沒問題嗎？(y/n)" "第一次可能要幾分鐘。"
ask "n" '^[YyNn]$' "請輸入 y 或 n"
if [[ "$REPLY" =~ ^[Yy]$ ]]; then
    ./gradlew :androidApp:assembleDebug || die "編譯失敗，但專案已經建立好了。請依上面的訊息排除後再編譯一次。"
fi

cat <<MSG

接著：
  1. cd "$TARGET"
  2. ./gradlew :shared:check                 跑測試和檢查
  3. 用 Android Studio 開啟專案；iOS 用 Xcode 開啟 iosApp/iosApp.xcodeproj
  4. 把 README.md 和 AGENTS.md 開頭的模板說明改成這個專案的介紹
  5. git add -A && git commit                第一個 commit

之後要改設定：
  iosApp/Configuration/Config.xcconfig       TEAM_ID、bundle id
  secrets.properties                         BASE_URL、API_KEY（不進版控）
MSG
