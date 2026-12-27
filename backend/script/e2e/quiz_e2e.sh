#!/usr/bin/env bash
# ----------------------------------------------------------------------------
# 学员端 e2e 验证脚本（做题闭环回归 + 学习统计增量断言 + 购买支付闭环）
# 前置：
#   1. MySQL 已建库并导入 ry_vue.sql / wx_quiz.sql / wx_quiz_menu.sql / wx_quiz_seed.sql
#   2. Redis 已启动（requirepass ruoyi123）
#   3. 后端已启动（CAPTCHA_ENABLE=false API_DECRYPT_ENABLED=false，监听 127.0.0.1:8080）
# 用法：bash backend/script/e2e/quiz_e2e.sh
# 说明：mock 登录固定 openid，同一学员跨次运行数据会累积，全部断言采用增量口径。
# ----------------------------------------------------------------------------
set -u
BASE="${BASE:-http://127.0.0.1:8080}"
CLIENT_ID="e5cd7e4891bf95d1d19206ce24a7b32e"
FREE_COURSE="8800000000000000901"
PAID_COURSE="2136864912828235778"
BLUEPRINT="8800000000000003001"
VIDEO_FILE="${VIDEO_FILE:-/tmp/test-video.mp4}"
TRIAL_VIDEO="8800000000000000211"
LOCKED_VIDEO="8800000000000000212"

PASS=0
FAIL=0
ok()  { PASS=$((PASS + 1)); echo "  ✔ $1"; }
bad() { FAIL=$((FAIL + 1)); echo "  ✘ $1"; }
assert_eq() { [ "$2" = "$3" ] && ok "$1" || bad "$1（实际=$2 期望=$3）"; }
assert_ge()  { [ "$2" -ge "$3" ] 2>/dev/null && ok "$1" || bad "$1（实际=$2 期望>=$3）"; }
assert_gt()  { [ "$2" -gt "$3" ] 2>/dev/null && ok "$1" || bad "$1（实际=$2 期望>$3）"; }

# 种子题目正确答案映射（题目 id 后 4 位 → 选项 key 数组）
ANS_MAP='{"1001":["W"],"1002":["R"],"1003":["W"],"1004":["W"],"1005":["R"],"1006":["R"],
"1011":["D"],"1012":["A"],"1013":["B"],"1021":["A"],"1022":["D"],"1023":["C"],"1024":["B"],"1025":["A"],
"1031":["A","B","C"],"1032":["A","B","C"],"1033":["A","B"],"1034":["A","B","C"],"1035":["A","B"],"1036":["A","B","C"]}'

json_field() { jq -r "$1" <<<"$2"; }
http() { curl -sS -m 20 "$@"; }

echo "== 1. 环境探活 =="
health=$(http "$BASE/api/course/list?pageNum=1&pageSize=1")
assert_eq "课程列表接口可用" "$(json_field '.code' "$health")" "200"

echo "== 2. 学员登录（mock） =="
login=$(http -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' -d '{"code":"e2e"}')
TOKEN=$(json_field '.data.token' "$login")
USER_ID=$(json_field '.data.userId' "$login")
assert_eq "学员登录成功" "$(json_field '.code' "$login")" "200"
[ -n "$TOKEN" ] && [ "$TOKEN" != "null" ] && ok "token 已下发" || bad "token 为空"
AUTH=(-H "Authorization: Bearer $TOKEN")

echo "== 3. 统计基线（练习前） =="
t0=$(http "$BASE/api/stats/today" "${AUTH[@]}")
s0=$(http "$BASE/api/stats/summary" "${AUTH[@]}")
c0=$(http "$BASE/api/stats/courses" "${AUTH[@]}")
T0_ANS=$(json_field '.data.answered // 0' "$t0")
T0_COR=$(json_field '.data.correct // 0' "$t0")
T0_SEC=$(json_field '.data.studySeconds // 0' "$t0")
S0_TOT=$(json_field '.data.totalAnswered // 0' "$s0")
S0_EXAM=$(json_field '.data.examCount // 0' "$s0")
S0_PASS=$(json_field '.data.examPassedCount // 0' "$s0")
S0_WRONG=$(json_field '.data.wrongCount // 0' "$s0")
assert_eq "今日概览接口" "$(json_field '.code' "$t0")" "200"
assert_eq "累计统计接口" "$(json_field '.code' "$s0")" "200"
assert_eq "课程进度接口" "$(json_field '.code' "$c0")" "200"

echo "== 4. 免费课一键开通（进入详情自动授权） =="
detail=$(http "$BASE/api/course/$FREE_COURSE" "${AUTH[@]}")
assert_eq "免费课详情接口" "$(json_field '.code' "$detail")" "200"
detail2=$(http "$BASE/api/course/$FREE_COURSE" "${AUTH[@]}")
assert_eq "重复进入详情幂等" "$(json_field '.code' "$detail2")" "200"
c4=$(http "$BASE/api/stats/courses" "${AUTH[@]}")
FREE_IN=$(jq -r --arg cid "$FREE_COURSE" '([.data[]? | select(.courseId == $cid)] | length) > 0' <<<"$c4")
assert_eq "免费课已在我的课程进度中" "$FREE_IN" "true"
FREE_TOTAL=$(jq -r --arg cid "$FREE_COURSE" 'first(.data[]? | select(.courseId == $cid) | .questionTotal // 0)' <<<"$c4")
assert_eq "免费课题库总题数=20" "$FREE_TOTAL" "20"

echo "== 5. 练习闭环（免费课 5 题：前 4 题答对、第 5 题故意答错） =="
start=$(http -X POST "$BASE/api/practice/start" "${AUTH[@]}" -H 'Content-Type: application/json' \
  -d "{\"courseId\":\"$FREE_COURSE\",\"mode\":\"SEQUENCE\",\"count\":5}")
SID=$(json_field '.data.id' "$start")
assert_eq "练习开始" "$(json_field '.code' "$start")" "200"
QCOUNT=$(json_field '.data.questions | length' "$start")
assert_eq "拉取题目数=5" "$QCOUNT" "5"

# 末题固定为本次答错题；先查它是否已在错题本（未掌握口径）——重复运行时 upsert 不新增条目
LAST_QID=$(json_field '.data.questions[-1].id' "$start")
wb_pre=$(http "$BASE/api/wrong-book?courseId=$FREE_COURSE&onlyUnmastered=true&pageNum=1&pageSize=50" "${AUTH[@]}")
WRONG_PRE=$(jq -r --arg q "$LAST_QID" '([.data.rows[]? | select((.questionId | tostring) == $q)] | length) > 0' <<<"$wb_pre")

# 逐题作答：jq 按答案映射出正确答案；第 5 题构造错误答案
i=0
WRONG_QID=""
while read -r payload; do
  i=$((i + 1))
  resp=$(http -X POST "$BASE/api/practice/$SID/answer" "${AUTH[@]}" -H 'Content-Type: application/json' -d "$payload")
  if [ $i -lt 5 ]; then
    assert_eq "第 $i 题判分正确" "$(json_field '.data.correct' "$resp")" "true"
  else
    assert_eq "第 $i 题判分错误（预期答错）" "$(json_field '.data.correct' "$resp")" "false"
    WRONG_QID=$(json_field '.questionId' "$payload")
  fi
done < <(jq -c --argjson ans "$ANS_MAP" '
  .data.questions as $qs
  | ($qs | length) as $n
  | $qs | to_entries[] | .key as $idx
  | .value.id as $qid
  | ($qid[-4:]) as $k
  | ($ans[$k]) as $c
  | (if $idx < ($n - 1) then $c
     elif ($c | length) == 1 then
       (if $c[0] == "R" then ["W"] elif $c[0] == "W" then ["R"]
        elif $c[0] == "A" then ["B"] else ["A"] end)
     else [$c[0]]
     end) as $ua
  | {questionId: $qid, userAnswer: $ua, durationMs: 3000}
' <<<"$start")
assert_eq "作答题数" "$i" "5"

finish=$(http -X POST "$BASE/api/practice/$SID/finish" "${AUTH[@]}")
assert_eq "练习结束汇总" "$(json_field '.code' "$finish")" "200"
assert_eq "练习答对数=4" "$(json_field '.data.correctCount' "$finish")" "4"

echo "== 6. 错题本 =="
wb=$(http "$BASE/api/wrong-book?courseId=$FREE_COURSE&onlyUnmastered=true&pageNum=1&pageSize=50" "${AUTH[@]}")
assert_eq "错题本分页" "$(json_field '.code' "$wb")" "200"
WB_HAS=$(jq -r --arg q "$WRONG_QID" '([.data.rows[]? | select((.questionId | tostring) == $q)] | length) > 0' <<<"$wb")
assert_eq "答错题已入错题本" "$WB_HAS" "true"

echo "== 7. 管理端生成兑换码并开通收费课 =="
alogin=$(http -X POST "$BASE/auth/login" -H "Content-Type: application/json" -H "clientid: $CLIENT_ID" \
  -d "{\"clientId\":\"$CLIENT_ID\",\"grantType\":\"password\",\"username\":\"admin\",\"password\":\"admin123\"}")
ATOKEN=$(json_field '.data.access_token' "$alogin")
assert_eq "管理端登录" "$(json_field '.code' "$alogin")" "200"
batch=$(http -X POST "$BASE/quiz/redeem/batch" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
  -H 'Content-Type: application/json' \
  -d "{\"name\":\"e2e批次\",\"courseId\":\"$PAID_COURSE\",\"totalCount\":1}")
CODE=$(json_field '.data[0].code' "$batch")
assert_eq "兑换码批次生成" "$(json_field '.code' "$batch")" "200"
[ -n "$CODE" ] && [ "$CODE" != "null" ] && ok "明文兑换码已取得" || bad "兑换码为空"

# 兑换兼容口径：新学员兑换成功 200；重复运行时学员已拥有该课程，接口按幂等前置返回 500+「已拥有该课程」
redeem=$(http -X POST "$BASE/api/redeem" "${AUTH[@]}" -H 'Content-Type: application/json' -d "{\"code\":\"$CODE\"}")
RCODE=$(json_field '.code' "$redeem")
RMSG=$(json_field '.msg' "$redeem")
if [ "$RCODE" = "200" ] || [[ "$RMSG" == *已拥有该课程* ]]; then
  ok "学员兑换开通收费课（code=$RCODE）"
else
  bad "学员兑换开通收费课（实际 code=$RCODE msg=$RMSG）"
fi

echo "== 8. 模拟考试闭环（全对 → 满分） =="
bps=$(http "$BASE/api/exam/blueprints?courseId=$PAID_COURSE" "${AUTH[@]}")
BP_ID=$(jq -r --arg bp "$BLUEPRINT" 'first(.data[]? | select((.id | tostring) == $bp) | .id // empty)' <<<"$bps" 2>/dev/null || true)
[ -z "$BP_ID" ] && BP_ID=$(json_field '.data[0].id' "$bps")
assert_eq "考试蓝图可见" "$(json_field '.code' "$bps")" "200"

estart=$(http -X POST "$BASE/api/exam/start?blueprintId=$BP_ID" "${AUTH[@]}")
AID=$(json_field '.data.id' "$estart")
EQCOUNT=$(json_field '.data.questions | length' "$estart")
assert_eq "开考组卷" "$(json_field '.code' "$estart")" "200"
assert_eq "卷面题数=12" "$EQCOUNT" "12"

while read -r payload; do
  http -X POST "$BASE/api/exam/attempts/$AID/answer" "${AUTH[@]}" -H 'Content-Type: application/json' -d "$payload" > /dev/null
done < <(jq -c --argjson ans "$ANS_MAP" '
  .data.questions[]
  | .id as $qid
  | ($ans[$qid[-4:]]) as $c
  | {questionId: $qid, userAnswer: $c}
' <<<"$estart")

report=$(http -X POST "$BASE/api/exam/attempts/$AID/submit" "${AUTH[@]}")
assert_eq "交卷判分" "$(json_field '.code' "$report")" "200"
assert_eq "满分 100" "$(json_field '.data.score' "$report")" "100"
assert_eq "判定及格" "$(json_field '.data.passed' "$report")" "true"

echo "== 9. 统计增量断言 =="
t1=$(http "$BASE/api/stats/today" "${AUTH[@]}")
s1=$(http "$BASE/api/stats/summary" "${AUTH[@]}")
c1=$(http "$BASE/api/stats/courses" "${AUTH[@]}")
assert_eq "今日答题 +5" "$(json_field '.data.answered' "$t1")" "$((T0_ANS + 5))"
assert_eq "今日答对 +4" "$(json_field '.data.correct' "$t1")" "$((T0_COR + 4))"
assert_gt "今日学习时长增加" "$(json_field '.data.studySeconds' "$t1")" "$T0_SEC"
assert_ge "连续学习天数 ≥1" "$(json_field '.data.streakDays' "$t1")" "1"
assert_eq "累计答题 +5" "$(json_field '.data.totalAnswered' "$s1")" "$((S0_TOT + 5))"
assert_eq "考试次数 +1" "$(json_field '.data.examCount' "$s1")" "$((S0_EXAM + 1))"
assert_eq "及格次数 +1" "$(json_field '.data.examPassedCount' "$s1")" "$((S0_PASS + 1))"
if [ "$WRONG_PRE" = "true" ]; then
  assert_eq "错题本条目数不变（重复错题 upsert 幂等）" "$(json_field '.data.wrongCount' "$s1")" "$S0_WRONG"
else
  assert_eq "错题本 +1（新错题入库）" "$(json_field '.data.wrongCount' "$s1")" "$((S0_WRONG + 1))"
fi
PAID_STAT=$(jq -r --arg cid "$PAID_COURSE" 'first(.data[]? | select(.courseId == $cid) | .examCount // 0)' <<<"$c1")
assert_ge "收费课考试次数 ≥1" "$PAID_STAT" "1"
FREE_ANS=$(jq -r --arg cid "$FREE_COURSE" 'first(.data[]? | select(.courseId == $cid) | .answered // 0)' <<<"$c1")
assert_ge "免费课已做题数 ≥5" "$FREE_ANS" "5"

echo "== 10. 购买支付闭环（FR-I04~I10，联调 mock 支付） =="
BUY_COURSE="2136864724491403266"

# 前置重置：回收学员对该课程的既有授权（ACTIVE → REVOKED），保证购买主流程可重复执行
enr=$(http "$BASE/quiz/enrollment/list?courseId=$BUY_COURSE&pageSize=20" \
  -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID")
assert_eq "管理端授权查询" "$(json_field '.code' "$enr")" "200"
ACTIVE_CNT=$(jq -r --arg u "$USER_ID" \
  '[.data.rows[]? | select(.status == "ACTIVE" and ((.userId|tostring) == $u))] | length' <<<"$enr")
if [ "$ACTIVE_CNT" -gt 0 ] 2>/dev/null; then
  rv=$(http -X PUT "$BASE/quiz/enrollment/revoke" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
    -H 'Content-Type: application/json' \
    -d "{\"userId\":\"$USER_ID\",\"courseId\":\"$BUY_COURSE\",\"revokedReason\":\"e2e购买流程重置\"}")
  assert_eq "回收既有授权" "$(json_field '.code' "$rv")" "200"
else
  ok "无既有授权，跳过回收"
fi

# 购买前：未拥有收费课
bd=$(http "$BASE/api/course/$BUY_COURSE" "${AUTH[@]}")
assert_eq "购买前课程详情" "$(json_field '.code' "$bd")" "200"
assert_eq "购买前未拥有该课程" "$(json_field '.data.authorized' "$bd")" "false"

# 未登录下单 401
noauth=$(http -X POST "$BASE/api/order" -H 'Content-Type: application/json' -d "{\"courseId\":\"$BUY_COURSE\"}")
assert_eq "未登录下单返回 401" "$(json_field '.code' "$noauth")" "401"

# 下单：金额快照、PENDING
oc=$(http -X POST "$BASE/api/order" "${AUTH[@]}" -H 'Content-Type: application/json' -d "{\"courseId\":\"$BUY_COURSE\"}")
assert_eq "下单成功" "$(json_field '.code' "$oc")" "200"
OID=$(json_field '.data.id' "$oc")
assert_eq "订单状态 PENDING" "$(json_field '.data.status' "$oc")" "PENDING"
assert_eq "金额快照 19900 分" "$(json_field '.data.amount' "$oc")" "19900"

# 重复下单：复用待支付订单（继续支付，§9.1；间隔 6s 避开防重提交窗口）
sleep 6
oc2=$(http -X POST "$BASE/api/order" "${AUTH[@]}" -H 'Content-Type: application/json' -d "{\"courseId\":\"$BUY_COURSE\"}")
assert_eq "重复下单复用待支付订单" "$(json_field '.data.id' "$oc2")" "$OID"
assert_eq "复用标记 reused=true" "$(json_field '.data.reused' "$oc2")" "true"

# 免费课下单被拒
foc=$(http -X POST "$BASE/api/order" "${AUTH[@]}" -H 'Content-Type: application/json' -d "{\"courseId\":\"$FREE_COURSE\"}")
assert_eq "免费课下单被拒" "$(json_field '.code' "$foc")" "500"
FMSG=$(json_field '.msg' "$foc")
[[ "$FMSG" == *免费* ]] && ok "免费课拒绝文案（$FMSG）" || bad "免费课拒绝文案（实际=$FMSG）"

# mock 支付：PENDING → PAID
pay=$(http -X POST "$BASE/api/order/$OID/pay" "${AUTH[@]}")
assert_eq "mock 支付成功" "$(json_field '.code' "$pay")" "200"
assert_eq "支付后状态 PAID" "$(json_field '.data.status' "$pay")" "PAID"
PAID_AT=$(json_field '.data.paidAt' "$pay")
[ -n "$PAID_AT" ] && [ "$PAID_AT" != "null" ] && ok "支付时间已回填" || bad "支付时间为空"

# 幂等：重复支付（间隔 6s 避开 5s 防重提交窗口）
sleep 6
pay2=$(http -X POST "$BASE/api/order/$OID/pay" "${AUTH[@]}")
assert_eq "重复支付幂等返回 200" "$(json_field '.code' "$pay2")" "200"
assert_eq "重复支付仍为 PAID" "$(json_field '.data.status' "$pay2")" "PAID"

# 已拥有后再下单被拒（幂等拦截）
oc3=$(http -X POST "$BASE/api/order" "${AUTH[@]}" -H 'Content-Type: application/json' -d "{\"courseId\":\"$BUY_COURSE\"}")
assert_eq "已拥有再下单被拒" "$(json_field '.code' "$oc3")" "500"
OMSG=$(json_field '.msg' "$oc3")
[[ "$OMSG" == *已拥有* ]] && ok "重复购买拦截文案（$OMSG）" || bad "重复购买拦截文案（实际=$OMSG）"

# 订单详情：支付记录 + 授权联动（FR-I10）
od=$(http "$BASE/api/order/$OID" "${AUTH[@]}")
assert_eq "订单详情" "$(json_field '.code' "$od")" "200"
assert_eq "详情授权状态已解锁" "$(json_field '.data.authorized' "$od")" "true"
assert_ge "支付记录条数 ≥1" "$(json_field '.data.payments | length' "$od")" "1"
TXID=$(json_field '.data.payments[0].transactionId' "$od")
[[ "$TXID" == MOCK* ]] && ok "mock 交易号已生成" || bad "mock 交易号异常（$TXID）"

# 我的订单列表：含新订单、状态/渠道文案（FR-I09）
ol=$(http "$BASE/api/order/list?pageNum=1&pageSize=10" "${AUTH[@]}")
assert_eq "我的订单分页" "$(json_field '.code' "$ol")" "200"
OL_HIT=$(jq -r --arg oid "$OID" '[.data.rows[]? | select((.id|tostring) == $oid)] | length' <<<"$ol")
assert_eq "订单列表包含新订单" "$OL_HIT" "1"
assert_eq "列表状态文案「已支付」" "$(json_field '.data.rows[0].statusText' "$ol")" "已支付"
assert_eq "列表渠道文案「微信虚拟支付」" "$(json_field '.data.rows[0].channelText' "$ol")" "微信虚拟支付"

# 课程详情授权联动
ad=$(http "$BASE/api/course/$BUY_COURSE" "${AUTH[@]}")
assert_eq "购买后课程已授权" "$(json_field '.data.authorized' "$ad")" "true"

echo "== 11. 视频播放闭环（FR-V06/V07/V08/V14/V15/V16，MinIO 签名 URL） =="
# 测试视频不存在则自动下载（1MB 公开测试片源）
[ -f "$VIDEO_FILE" ] || curl -sL -m 60 -x "${HTTP_PROXY:-http://127.0.0.1:18080}" -o "$VIDEO_FILE" \
  https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/360/Big_Buck_Bunny_360_10s_1MB.mp4

# 管理端上传视频到 MinIO 私有桶
up=$(http -X POST "$BASE/quiz/video/upload" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
  -F "file=@$VIDEO_FILE;type=video/mp4")
assert_eq "管理端视频上传 MinIO" "$(json_field '.code' "$up")" "200"
OBJECT_KEY=$(json_field '.data' "$up")
[[ "$OBJECT_KEY" == video/* ]] && ok "返回 objectKey（$OBJECT_KEY）" || bad "objectKey 异常（$OBJECT_KEY）"

# 复用或新增 e2e 课时（重复运行不堆积课时，仅替换视频地址）
vl=$(http "$BASE/quiz/video/list?courseId=$PAID_COURSE&title=e2eMinIO课时" \
  -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID")
VID=$(jq -r 'first(.data.rows[]? | .id) // empty' <<<"$vl")
if [ -n "$VID" ]; then
  vb=$(http -X PUT "$BASE/quiz/video" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
    -H 'Content-Type: application/json' \
    -d "{\"id\":$VID,\"courseId\":$PAID_COURSE,\"chapterId\":8800000000000000201,\"title\":\"e2eMinIO课时\",\"duration\":10,\"fileUrl\":\"$OBJECT_KEY\",\"sort\":99}")
  assert_eq "更新 e2e 课时视频地址" "$(json_field '.code' "$vb")" "200"
else
  vb=$(http -X POST "$BASE/quiz/video" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
    -H 'Content-Type: application/json' \
    -d "{\"courseId\":$PAID_COURSE,\"chapterId\":8800000000000000201,\"title\":\"e2eMinIO课时\",\"duration\":10,\"fileUrl\":\"$OBJECT_KEY\",\"sort\":99}")
  assert_eq "新增 e2e 课时" "$(json_field '.code' "$vb")" "200"
  VID=$(http "$BASE/quiz/video/list?courseId=$PAID_COURSE&title=e2eMinIO课时" \
    -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" | jq -r 'first(.data.rows[]? | .id)')
fi

# 学员已拥有收费课（§7 兑换）→ play-auth 返回签名 URL
pa=$(http -X POST "$BASE/api/videos/$VID/play-auth" "${AUTH[@]}")
assert_eq "播放鉴权（已授权课时）" "$(json_field '.code' "$pa")" "200"
assert_eq "签名有效期 7200 秒" "$(json_field '.data.expiresInSeconds' "$pa")" "7200"
PLAY_URL=$(json_field '.data.playUrl' "$pa")
[[ "$PLAY_URL" == *X-Amz-Signature* ]] && ok "返回 MinIO 签名 URL" || bad "签名 URL 异常（$PLAY_URL）"
# publicEndpoint 配置为相对路径（/minio-video）时换算为 MinIO 直连绝对 URL 再验证下载
case "$PLAY_URL" in
  /*) PLAY_URL="http://127.0.0.1:9100${PLAY_URL#/minio-video}" ;;
esac
signed_code=$(curl -s -o /dev/null -w '%{http_code}' "$PLAY_URL")
assert_eq "签名 URL 可下载视频" "$signed_code" "200"
raw_code=$(curl -s -o /dev/null -w '%{http_code}' "http://127.0.0.1:9100/quiz-video/$OBJECT_KEY")
assert_eq "裸访问私有对象被拒（403）" "$raw_code" "403"

# 断点续看：基线 → 两次上报（各 +15s）→ 查询与 play-auth 返回断点
pg0=$(http "$BASE/api/videos/$VID/progress" "${AUTH[@]}")
W0=$(json_field '.data.watchedSeconds // 0' "$pg0")
r1=$(http -X POST "$BASE/api/videos/$VID/progress" "${AUTH[@]}" -H 'Content-Type: application/json' \
  -d '{"positionSeconds":5,"watchedDeltaSeconds":15}')
assert_eq "进度上报断点=5" "$(json_field '.data.lastPositionSeconds' "$r1")" "5"
r2=$(http -X POST "$BASE/api/videos/$VID/progress" "${AUTH[@]}" -H 'Content-Type: application/json' \
  -d '{"positionSeconds":8,"watchedDeltaSeconds":15}')
assert_eq "有效观看累计 +30" "$(json_field '.data.watchedSeconds' "$r2")" "$((W0 + 30))"
assert_eq "观看 ≥90% 判课时完成" "$(json_field '.data.completed' "$r2")" "1"
pg1=$(http "$BASE/api/videos/$VID/progress" "${AUTH[@]}")
assert_eq "断点位置已保存=8" "$(json_field '.data.lastPositionSeconds' "$pg1")" "8"
pa2=$(http -X POST "$BASE/api/videos/$VID/play-auth" "${AUTH[@]}")
assert_eq "play-auth 返回断点=8" "$(json_field '.data.lastPositionSeconds' "$pa2")" "8"

# 目录携带学习进度（FR-V08）
ch=$(http "$BASE/api/course/$PAID_COURSE/chapters" "${AUTH[@]}")
CH_W=$(jq -r --arg v "$VID" '[.data[] | .videos[] | select((.id|tostring)==$v)] | first | .watchedSeconds' <<<"$ch")
assert_eq "目录课时进度一致" "$CH_W" "$((W0 + 30))"

# 试看：游客可播放试看课时（外链直出），非试看拒绝；未登录上报 401
tp=$(http -X POST "$BASE/api/videos/$TRIAL_VIDEO/play-auth")
assert_eq "游客试看鉴权" "$(json_field '.code' "$tp")" "200"
assert_eq "试看标记 trial=true" "$(json_field '.data.trial' "$tp")" "true"
assert_eq "试看外链直出" "$(json_field '.data.playUrl' "$tp")" "https://media.w3.org/2010/05/sintel/trailer.mp4"
lp=$(http -X POST "$BASE/api/videos/$LOCKED_VIDEO/play-auth")
assert_eq "游客非试看课时拒绝" "$(json_field '.code' "$lp")" "500"
np=$(http -X POST "$BASE/api/videos/$VID/progress" -H 'Content-Type: application/json' -d '{"positionSeconds":1}')
assert_eq "未登录上报返回 401" "$(json_field '.code' "$np")" "401"

echo "== 12. 售后工单闭环（FR-I13/AC-28，技术处理不退款） =="
# 提交工单：从订单详情入口携带订单/课程（FR-I10 售后入口），关联第 10 节购买订单
tk=$(http -X POST "$BASE/api/after-sales" "${AUTH[@]}" -H 'Content-Type: application/json' \
  -d "{\"type\":\"UNLOCKED\",\"content\":\"e2e：支付成功但课程未解锁，请核实授权\",\"courseId\":\"$BUY_COURSE\",\"orderId\":\"$OID\"}")
assert_eq "提交工单" "$(json_field '.code' "$tk")" "200"
TK_ID=$(json_field '.data.id' "$tk")
TK_NO=$(json_field '.data.ticketNo' "$tk")
assert_eq "工单初始状态 OPEN" "$(json_field '.data.status' "$tk")" "OPEN"
assert_eq "工单类型文案" "$(json_field '.data.typeText' "$tk")" "课程未解锁"
[[ "$TK_NO" == AS* ]] && ok "工单号 AS 前缀（$TK_NO）" || bad "工单号异常（$TK_NO）"

# 退款类工单被拒（§8.6 不支持退款；间隔 6s 避开防重提交窗口，验证类型校验本身）
sleep 6
btk=$(http -X POST "$BASE/api/after-sales" "${AUTH[@]}" -H 'Content-Type: application/json' \
  -d '{"type":"REFUND","content":"申请退款"}')
[ "$(json_field '.code' "$btk")" != "200" ] && ok "退款类工单被拒（无退款入口）" \
  || bad "退款类工单应被拒（实际 code=$(json_field '.code' "$btk")）"

# 学员侧：我的工单列表 + 详情
tks=$(http "$BASE/api/after-sales/list?pageNum=1&pageSize=50" "${AUTH[@]}")
assert_eq "我的工单分页" "$(json_field '.code' "$tks")" "200"
TK_IN=$(jq -r --arg id "$TK_ID" '([.data.rows[]? | select((.id|tostring) == $id)] | length) > 0' <<<"$tks")
assert_eq "新工单在列表中" "$TK_IN" "true"
tkd=$(http "$BASE/api/after-sales/$TK_ID" "${AUTH[@]}")
assert_eq "工单详情" "$(json_field '.code' "$tkd")" "200"
assert_eq "详情状态 OPEN" "$(json_field '.data.status' "$tkd")" "OPEN"

# 越权/不存在：学员查看非本人工单被拒
otk=$(http "$BASE/api/after-sales/999999" "${AUTH[@]}")
[ "$(json_field '.code' "$otk")" != "200" ] && ok "不存在工单不可见" || bad "不存在工单应被拒"

# 管理端：按工单号检索 + 处理闭环（FR-AO04/05，状态机校验）
alist=$(http "$BASE/quiz/afterSales/list?ticketNo=$TK_NO" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID")
assert_eq "管理端按工单号检索" "$(json_field '.code' "$alist")" "200"
ADM_HAS=$(jq -r --arg no "$TK_NO" '([.data.rows[]? | select(.ticketNo == $no)] | length) > 0' <<<"$alist")
assert_eq "管理端找到工单" "$ADM_HAS" "true"
p1=$(http -X POST "$BASE/quiz/afterSales/$TK_ID/process" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
  -H 'Content-Type: application/json' -d '{"action":"PROCESSING","reply":"已受理，正在核实支付与授权记录"}')
assert_eq "工单受理 OPEN→PROCESSING" "$(json_field '.code' "$p1")" "200"
p2=$(http -X POST "$BASE/quiz/afterSales/$TK_ID/process" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
  -H 'Content-Type: application/json' -d '{"action":"PROCESSING","reply":"重复受理应被拒绝"}')
[ "$(json_field '.code' "$p2")" != "200" ] && ok "处理中工单重复受理被拒" || bad "重复受理应被拒"
p3=$(http -X POST "$BASE/quiz/afterSales/$TK_ID/process" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
  -H 'Content-Type: application/json' -d '{"action":"RESOLVED","reply":"已补发课程授权，请刷新我的课程查看"}')
assert_eq "工单解决 PROCESSING→RESOLVED" "$(json_field '.code' "$p3")" "200"
p4=$(http -X POST "$BASE/quiz/afterSales/$TK_ID/process" -H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID" \
  -H 'Content-Type: application/json' -d '{"action":"RESOLVED","reply":"完结后不应再处理"}')
[ "$(json_field '.code' "$p4")" != "200" ] && ok "已完结工单不可再处理" || bad "完结工单再处理应被拒"

# 学员侧看到客服回复与最终状态（FR-I13 客服回复）
tkd2=$(http "$BASE/api/after-sales/$TK_ID" "${AUTH[@]}")
assert_eq "学员侧状态已解决" "$(json_field '.data.status' "$tkd2")" "RESOLVED"
assert_eq "学员侧状态文案" "$(json_field '.data.statusText' "$tkd2")" "已解决"
assert_eq "学员侧可见客服回复" "$(json_field '.data.reply' "$tkd2")" "已补发课程授权，请刷新我的课程查看"

echo "== 13. 管理端数据看板（FR-AD01~AD08 / §7.13 AS01~AS06） =="
ADMIN=(-H "Authorization: Bearer $ATOKEN" -H "clientid: $CLIENT_ID")
db_today=$(http "$BASE/quiz/dashboard/today" "${ADMIN[@]}")
assert_eq "看板今日数据接口" "$(json_field '.code' "$db_today")" "200"
assert_ge "今日新增学员 ≥1" "$(json_field '.data.todayNewUsers' "$db_today")" "1"
assert_ge "今日活跃学员 ≥1" "$(json_field '.data.todayActiveUsers' "$db_today")" "1"
assert_ge "今日答题数 ≥17（练习5+考试12）" "$(json_field '.data.todayAnswers' "$db_today")" "17"
assert_ge "今日付费学员 ≥1" "$(json_field '.data.todayPaidUsers' "$db_today")" "1"
assert_ge "今日开通授权 ≥2（兑换+购买）" "$(json_field '.data.todayEnrollments' "$db_today")" "2"
assert_ge "今日订单数 ≥2" "$(json_field '.data.todayOrders' "$db_today")" "2"
assert_gt "今日 GMV>0（分）" "$(json_field '.data.todayGmv' "$db_today")" "0"

db_sum=$(http "$BASE/quiz/dashboard/summary" "${ADMIN[@]}")
assert_eq "看板累计概览接口" "$(json_field '.code' "$db_sum")" "200"
assert_ge "学员总数 ≥1" "$(json_field '.data.totalUsers' "$db_sum")" "1"
assert_ge "上架课程 ≥1" "$(json_field '.data.totalCoursesOn' "$db_sum")" "1"
assert_ge "已发布题目 ≥20" "$(json_field '.data.totalQuestionsPublished' "$db_sum")" "20"
assert_ge "生效授权 ≥2" "$(json_field '.data.totalEnrollmentsActive' "$db_sum")" "2"
assert_gt "累计 GMV>0" "$(json_field '.data.totalGmv' "$db_sum")" "0"
assert_ge "累计答题数 ≥17" "$(json_field '.data.totalAnswers' "$db_sum")" "17"
DB_RATE=$(json_field '.data.answerCorrectRate' "$db_sum")
assert_ge "答题正确率为 0~100 数值" "$DB_RATE" "0"
assert_ge "考试次数 ≥1" "$(json_field '.data.examAttempts' "$db_sum")" "1"
assert_ge "考试通过率为 0~100 数值" "$(json_field '.data.examPassRate' "$db_sum")" "0"
assert_ge "视频学习学员 ≥1" "$(json_field '.data.videoLearners' "$db_sum")" "1"
assert_ge "已完课时数 ≥1" "$(json_field '.data.videoCompletedCount' "$db_sum")" "1"
assert_gt "平均观看时长 >0 秒" "$(json_field '.data.avgWatchSeconds' "$db_sum")" "0"

db_tr=$(http "$BASE/quiz/dashboard/trend?days=7" "${ADMIN[@]}")
assert_eq "看板 7 天趋势接口" "$(json_field '.code' "$db_tr")" "200"
assert_eq "趋势点数=7" "$(json_field '.data | length' "$db_tr")" "7"
assert_ge "趋势末日答题数 ≥12（本日考试12题）" "$(json_field '.data[-1].answers' "$db_tr")" "12"
assert_eq "趋势末日为今天" "$(json_field '.data[-1].date' "$db_tr")" "$(date +%F)"
assert_ge "趋势末日新增学员 ≥1" "$(json_field '.data[-1].newUsers' "$db_tr")" "1"

db_al=$(http "$BASE/quiz/dashboard/alerts" "${ADMIN[@]}")
assert_eq "看板运营告警接口" "$(json_field '.code' "$db_al")" "200"
assert_ge "掉单数字段存在且 ≥0" "$(json_field '.data.droppedOrders' "$db_al")" "0"
assert_ge "支付失败订单数字段存在且 ≥0" "$(json_field '.data.failedOrders' "$db_al")" "0"
assert_ge "待处理工单数字段存在且 ≥0" "$(json_field '.data.openTickets' "$db_al")" "0"
assert_ge "处理中工单数字段存在且 ≥0" "$(json_field '.data.processingTickets' "$db_al")" "0"

echo "== 14. 鉴权与登出 =="
nouser=$(http "$BASE/api/stats/today")
assert_eq "未登录访问统计返回 401" "$(json_field '.code' "$nouser")" "401"
logout=$(http -X POST "$BASE/api/auth/logout" "${AUTH[@]}")
assert_eq "学员登出" "$(json_field '.code' "$logout")" "200"

echo
echo "===================="
echo "PASS=$PASS FAIL=$FAIL"
[ "$FAIL" -eq 0 ] && echo "ALL PASS ✔" || echo "存在失败项，请检查 ✘"
exit $([ "$FAIL" -eq 0 ] && echo 0 || echo 1)
