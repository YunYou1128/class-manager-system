/**
 * 18 位身份证前端校验（与后端 IdCardUtil 同一套算法）。
 *
 * 前端拦一道只是为了体验（不用等接口往返），后端必须再校验一次。
 */
const WEIGHT = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
const CHECK = ['1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2']

export function isValidIdCard(value) {
  if (!value) return true // 可空，空视为合法
  const s = String(value).trim().toUpperCase()
  if (!/^\d{17}[\dX]$/.test(s)) return false

  let sum = 0
  for (let i = 0; i < 17; i++) sum += Number(s[i]) * WEIGHT[i]
  if (s[17] !== CHECK[sum % 11]) return false

  const y = Number(s.slice(6, 10))
  const m = Number(s.slice(10, 12))
  const d = Number(s.slice(12, 14))
  const dt = new Date(y, m - 1, d)
  return dt.getFullYear() === y && dt.getMonth() === m - 1 && dt.getDate() === d && y >= 1900
}

export function birthdayFromIdCard(value) {
  if (!isValidIdCard(value) || !value) return null
  const s = String(value).trim()
  return `${s.slice(6, 10)}-${s.slice(10, 12)}-${s.slice(12, 14)}`
}

export function genderFromIdCard(value) {
  if (!isValidIdCard(value) || !value) return null
  return Number(String(value).trim()[16]) % 2 === 1 ? 1 : 2
}

export function maskIdCard(value) {
  if (!value) return ''
  const s = String(value)
  return s.length <= 8 ? '****' : `${s.slice(0, 4)}**********${s.slice(-4)}`
}
