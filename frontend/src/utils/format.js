function pad(n) {
  return String(n).padStart(2, '0')
}

/** 金额格式化：整数默认不带小数，非整数保留两位 */
export function money(value, decimals) {
  const n = Number(value || 0)
  const d = decimals === undefined ? (Number.isInteger(n) ? 0 : 2) : decimals
  return n.toLocaleString('zh-CN', { minimumFractionDigits: d, maximumFractionDigits: d })
}

/** 金额（固定两位小数） */
export function money2(value) {
  return money(value, 2)
}

/** "2026-12-22 12:00:00" -> "12-22 12:00" */
export function fmtDateTime(value) {
  if (!value) return '—'
  return String(value).slice(5, 16)
}

/** "2026-12-22 12:00:00" -> "2026-12-22 12:00" */
export function fmtDateTimeFull(value) {
  if (!value) return '—'
  return String(value).slice(0, 16)
}

/** "2026-12-22 12:00:00" -> "2026-12-22" */
export function fmtDate(value) {
  if (!value) return '—'
  return String(value).slice(0, 10)
}

/** 今天的日期字符串 yyyy-MM-dd */
export function todayStr(offsetDays = 0) {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 日期字符串加减天数 */
export function addDays(dateStr, days) {
  const parts = String(dateStr).split('-').map(Number)
  const d = new Date(parts[0], parts[1] - 1, parts[2])
  d.setDate(d.getDate() + Number(days || 0))
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 两个 yyyy-MM-dd 之间相差的天数（b - a） */
export function daysBetween(a, b) {
  if (!a || !b) return 0
  const da = new Date(String(a).replace(/-/g, '/'))
  const db = new Date(String(b).replace(/-/g, '/'))
  return Math.round((db - da) / 86400000)
}

export function assetTag(id) {
  return '#PC-' + String(id || 0).padStart(3, '0')
}

export function percent(part, total) {
  if (!total) return '0%'
  return Math.round((Number(part) / Number(total)) * 100) + '%'
}

/** 剩余时间倒计时文本，返回 { text, expired } */
export function countdown(targetTime) {
  if (!targetTime) return { text: '--:--', expired: true }
  const target = new Date(String(targetTime).replace(/-/g, '/')).getTime()
  const diff = target - Date.now()
  if (diff <= 0) return { text: '00:00', expired: true }
  const totalSeconds = Math.floor(diff / 1000)
  const m = Math.floor(totalSeconds / 60)
  const s = totalSeconds % 60
  return { text: `${pad(m)}:${pad(s)}`, expired: false }
}
