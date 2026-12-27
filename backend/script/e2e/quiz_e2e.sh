#!/usr/bin/env bash
# ----------------------------------------------------------------------------
# 学员端 e2e 验证脚本（做题闭环回归 + 学习统计增量断言）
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

echo "== 10. 鉴权与登出 =="
nouser=$(http "$BASE/api/stats/today")
assert_eq "未登录访问统计返回 401" "$(json_field '.code' "$nouser")" "401"
logout=$(http -X POST "$BASE/api/auth/logout" "${AUTH[@]}")
assert_eq "学员登出" "$(json_field '.code' "$logout")" "200"

echo
echo "===================="
echo "PASS=$PASS FAIL=$FAIL"
[ "$FAIL" -eq 0 ] && echo "ALL PASS ✔" || echo "存在失败项，请检查 ✘"
exit $([ "$FAIL" -eq 0 ] && echo 0 || echo 1)
