/**
 * 全系统统一的时间 / 状态格式化工具（硬性要求第 9 条：统一调用）。
 * 后端按 yyyy-MM-dd HH:mm:ss 返回字符串，这里只做空值兜底与切片。
 */
function pad(n) {
  return n < 10 ? '0' + n : '' + n
}

export function formatTime(value, withSeconds = false) {
  if (!value) return '—'
  if (typeof value === 'string') {
    if (value.length >= 19 && withSeconds) return value.slice(0, 19).replace('T', ' ')
    if (value.length >= 16) return value.slice(0, 16).replace('T', ' ')
    return value
  }
  const d = new Date(value)
  if (isNaN(d.getTime())) return '—'
  const base = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  return withSeconds ? `${base}:${pad(d.getSeconds())}` : base
}

export function formatDate(value) {
  if (!value) return '—'
  if (typeof value === 'string') return value.slice(0, 10)
  const d = new Date(value)
  if (isNaN(d.getTime())) return '—'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function today() {
  const d = new Date()
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function currentMonth() {
  const d = new Date()
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`
}

export function money(v) {
  if (v === null || v === undefined || v === '') return '—'
  return '¥' + Number(v).toFixed(2)
}

/** 订单状态：0 待拍摄 1 已拍摄 2 选片中 3 修片中 4 已交付 5 已取消 */
export function orderText(v) {
  return { 0: '待拍摄', 1: '已拍摄', 2: '选片中', 3: '修片中', 4: '已交付', 5: '已取消' }[v] || '—'
}
export function orderType(v) {
  return { 0: '', 1: 'ice', 2: 'info', 3: 'info', 4: 'ok', 5: '' }[v] || ''
}

/** 修片任务：0 待领取 1 修图中 2 待确认 3 已确认 4 返工中 */
export function taskText(v) {
  return { 0: '待领取', 1: '修图中', 2: '待确认', 3: '已确认', 4: '返工中' }[v] || '—'
}
export function taskType(v) {
  return { 0: '', 1: 'info', 2: 'warn', 3: 'ok', 4: 'bad' }[v] || ''
}
export function taskProgress(v) {
  return { 0: 0, 1: 45, 2: 80, 3: 100, 4: 60 }[v] ?? 0
}

/** 档期：0 可约 1 已定 2 停用 */
export function slotText(v) {
  return { 0: '可约', 1: '已定', 2: '停用' }[v] || '未排'
}
export function slotType(v) {
  return { 0: 'ok', 1: 'info', 2: '' }[v] || ''
}

/** 加选审核：0 无需 1 待审核 2 已通过 3 已驳回 */
export function approveText(v) {
  return { 0: '无需审核', 1: '待店长审核', 2: '已通过', 3: '已驳回' }[v] || '—'
}
export function approveType(v) {
  return { 0: '', 1: 'warn', 2: 'ok', 3: 'bad' }[v] || ''
}

/** 支付状态 */
export function payText(v) {
  return { 0: '未支付', 1: '已付定金', 2: '已付全款' }[v] || '—'
}

/** 公告状态 */
export function noticeText(v) {
  return { 0: '草稿', 1: '已发布', 2: '已下线' }[v] || '—'
}
export function noticeType(v) {
  return { 0: 'warn', 1: 'ok', 2: '' }[v] || ''
}

/** 角色中文名 */
export function roleText(code) {
  return {
    manager: '店长',
    photographer: '摄影师',
    retoucher: '修图师',
    customer: '客户'
  }[code] || code || '—'
}

/** 结算对象类型 */
export function targetTypeText(v) {
  return { photographer: '摄影师', retoucher: '修图师' }[v] || v || '—'
}
