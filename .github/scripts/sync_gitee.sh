#!/usr/bin/env bash
set -euo pipefail
: "${GITEE_TOKEN:?Configure GITEE_TOKEN in GitHub Actions secrets}"
repo=$(sed -n 's/^duji\.update\.gitee=//p' gradle.properties)
[[ "$repo" == QNquenan/DuJi ]]
api="https://gitee.com/api/v5/repos/$repo"
tag=${RELEASE_TAG:?}
apk="DuJi-$tag.apk"
commit=${RELEASE_COMMIT:?}
[[ "$commit" =~ ^[a-f0-9]{40}$ ]]
jq -e --arg tag "$tag" '.tagName == $tag' release.json > /dev/null

for attempt in {1..30}; do
  if curl -fsS --max-time 12 "$api/commits/$commit" | jq -e --arg sha "$commit" '.sha == $sha' > /dev/null; then
    break
  fi
  if [[ $attempt == 30 ]]; then
    echo 'Gitee 尚未同步目标提交，请刷新 Pull 镜像后重新运行失败的任务。' >&2
    exit 1
  fi
  sleep 15
done

status=$(curl -sS --retry 3 -o gitee.json -w '%{http_code}' "$api/releases/tags/$tag")
if [[ $status == 200 ]] && jq -e '. == null' gitee.json > /dev/null; then
  status=404
fi
case "$status" in
  404)
    jq --arg sha "$commit" '{access_token: env.GITEE_TOKEN, tag_name: .tagName, name, body,
      target_commitish: $sha, prerelease: false}' release.json |
      curl -fsS -H 'Content-Type: application/json' --data-binary @- "$api/releases" > gitee.json
    ;;
  200)
    jq -e --slurpfile gh release.json '
      .tag_name == $gh[0].tagName and .name == $gh[0].name and
      (.body | gsub("\r\n"; "\n") | rtrimstr("\n")) == ($gh[0].body | rtrimstr("\n"))
    ' gitee.json > /dev/null || { echo "Gitee 已有不同的发行说明，停止同步。"; exit 1; }
    ;;
  *) echo "Gitee HTTP $status" >&2; exit 1 ;;
esac

id=$(jq -er '.id | numbers' gitee.json)
if ! jq -e --arg name "$apk" 'any(.assets[]?; .name == $name)' gitee.json > /dev/null; then
  printf '%s' "$GITEE_TOKEN" | curl -fsS -F 'access_token=<-' -F "file=@$apk" \
    "$api/releases/$id/attach_files" -o /dev/null
fi

url=$(curl -fsS --retry 3 "$api/releases/$id" |
  jq -er --arg name "$apk" '.assets[] | select(.name == $name) | .browser_download_url')
[[ "$url" == https://gitee.com/* ]]
curl -fsSL --proto '=https' --retry 3 "$url" | cmp "$apk" -
echo "Gitee $tag 已同步，APK 与 GitHub 逐字节一致。"
