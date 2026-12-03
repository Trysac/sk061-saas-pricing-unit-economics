# Lite checks for the costs file: SK061-R01, R02, R03, R06, R07.
# awk uses floating point, so figures are approximate; the CLI is exact.
function val(s) {
  sub(/^[^:]*:[ ]*/, "", s)
  sub(/[ ]*#.*$/, "", s)
  gsub(/^["']|["']$/, "", s)
  return s
}
function emit(l, rule, msg) {
  printf "%s:%d: %s %s\n", file, l, rule, msg
  found++
}
{ line = $0; sub(/\r$/, "", line) }
line ~ /^[ ]*(#.*)?$/ { next }
line ~ /^currency:/ { cur = val(line); next }
line ~ /^margin_threshold:/ { thr = val(line); next }
line ~ /^infra_fixed:/ { fixed = val(line) + 0; next }
line ~ /^infra_per_user:/ { per = val(line) + 0; next }
line ~ /^churn:/ { churn = val(line); next }
line ~ /^llm:/ { sec = "llm"; next }
line ~ /^plans:/ { sec = "plans"; next }
line ~ /^[^ ]/ { sec = ""; next }
sec == "llm" && line ~ /^[ ]+tokens_per_user:/ { tok = val(line); next }
sec == "llm" && line ~ /^[ ]+price_per_million_tokens:/ { ppm = val(line); next }
sec == "plans" && line ~ /^[ ]+- name:/ { np++; name[np] = val(line); lineno[np] = NR; next }
sec == "plans" && line ~ /^[ ]+price:/ { price[np] = val(line) + 0; next }
sec == "plans" && line ~ /^[ ]+users:/ { users[np] = val(line) + 0; next }
sec == "plans" && line ~ /^[ ]+usage_cap:/ { cap[np] = val(line); next }
END {
  if (thr == "") thr = 70
  for (i = 1; i <= np; i++) total += users[i]
  fp = (total > 0) ? fixed / total : 0
  for (i = 1; i <= np; i++) {
    t = (cap[i] != "") ? cap[i] + 0 : tok + 0
    profit = price[i] - per - t * ppm / 1000000 - fp
    if (price[i] > 0) {
      pct = profit / price[i] * 100
      low = (pct < thr + 0)
    } else {
      pct = 0
      low = (profit < 0)
    }
    if (low) emit(lineno[i], "SK061-R01", sprintf("plan %s: gross margin %.2f%% is below the %s%% threshold", name[i], pct, thr))
  }
  for (i = 1; i <= np; i++) {
    if (cap[i] == "") emit(lineno[i], "SK061-R02", sprintf("plan %s has no usage_cap", name[i]))
  }
  if (churn == "") emit(1, "SK061-R03", "churn is missing; LTV cannot be computed")
  if (tok == "" || ppm == "") emit(1, "SK061-R06", "LLM cost is omitted; assumed 0")
  if (cur == "") emit(1, "SK061-R07", "currency is not declared")
  exit (found > 0 ? 1 : 0)
}
