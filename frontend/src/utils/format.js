export function money(value) {
  const n = Number(value || 0)
  return '¥' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function num(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

export function dt(ts) {
  if (!ts) return '-'
  const d = new Date(ts)
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getMonth() + 1}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

export function dtFull(ts) {
  if (!ts) return '-'
  const d = new Date(ts)
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

/** 剩余时间文字，例如 "还剩 2 天 3 小时" */
export function remainText(ts) {
  if (!ts) return ''
  const diff = ts - Date.now()
  if (diff <= 0) return '已到期'
  const day = Math.floor(diff / 86400000)
  const hour = Math.floor((diff % 86400000) / 3600000)
  const min = Math.floor((diff % 3600000) / 60000)
  if (day > 0) return `还剩 ${day} 天 ${hour} 小时`
  if (hour > 0) return `还剩 ${hour} 小时 ${min} 分`
  return `还剩 ${min} 分`
}

/** 倒计时 HH:MM:SS */
export function countdown(ts) {
  if (!ts) return ''
  const diff = Math.max(0, ts - Date.now())
  const h = Math.floor(diff / 3600000)
  const m = Math.floor((diff % 3600000) / 60000)
  const s = Math.floor((diff % 60000) / 1000)
  const p = (n) => String(n).padStart(2, '0')
  return `${p(h)}:${p(m)}:${p(s)}`
}

export const ORDER_STATUS = {
  TO_PAY: { text: '待付款', type: 'warn' },
  TO_DELIVER: { text: '待卖家交付', type: 'warn' },
  TO_ACCEPT: { text: '待买家验收', type: 'acc' },
  RENTING: { text: '租赁中', type: 'acc' },
  COMPLETED: { text: '已完成', type: 'ok' },
  DISPUTE: { text: '纠纷处理中', type: 'danger' },
  CANCELLED: { text: '已取消', type: '' },
  REFUNDED: { text: '已退款', type: 'danger' }
}

export const PRODUCT_STATUS = {
  DRAFT: { text: '草稿', type: '' },
  PENDING: { text: '待审核', type: 'warn' },
  ON_SALE: { text: '在售', type: 'ok' },
  REJECTED: { text: '审核驳回', type: 'danger' },
  PAUSED: { text: '暂停中', type: 'warn' },
  TRADING: { text: '交易中', type: 'acc' },
  SOLD: { text: '已售出', type: '' },
  OFF_SHELF: { text: '已下架', type: '' }
}

export const DISPUTE_STATE = {
  SELLER_REPLY: { text: '等待卖家答辩', type: 'warn' },
  JUDGING: { text: '待平台裁决', type: 'acc' },
  DONE: { text: '已裁决', type: 'ok' }
}

export const WITHDRAW_STATUS = {
  PENDING: { text: '待审核', type: 'warn' },
  DONE: { text: '已打款', type: 'ok' },
  REJECTED: { text: '已驳回', type: 'danger' }
}

export const LEDGER_TYPE = {
  SETTLE_IN: '结算入账',
  RELEASE_TO_AVAILABLE: '售后期满转可提',
  DISPUTE_FREEZE: '争议冻结',
  DISPUTE_FREEZE_RELEASE: '冻结解除',
  DISPUTE_UNFREEZE: '解冻结算',
  REFUND_OFFSET: '退款冲销/欠款',
  WITHDRAW_APPLY: '提现申请',
  WITHDRAW_DONE: '提现打款',
  WITHDRAW_REJECT: '提现驳回退回',
  DEBT_OFFSET: '抵扣欠款'
}

export const MODE_TEXT = { SALE: '整号出售', RENT: '账号出租' }

export const GAMES = {
  王者荣耀: { mk: 'WZ', g: ['#F97A3C', '#B81E4E'] },
  原神: { mk: 'YS', g: ['#4FA8E0', '#1F4E80'] },
  和平精英: { mk: 'PJ', g: ['#E8B33C', '#8F5A12'] },
  英雄联盟: { mk: 'LOL', g: ['#3B9EDB', '#173E63'] },
  穿越火线: { mk: 'CF', g: ['#C2410C', '#6B2410'] },
  第五人格: { mk: 'IDV', g: ['#7C6BFF', '#3B2C7A'] },
  永劫无间: { mk: 'NAR', g: ['#5AD1C4', '#155A5A'] }
}

export const GAME_LIST = Object.keys(GAMES)

export function gameStyle(game) {
  const conf = GAMES[game] || { g: ['#2E3648', '#151A24'] }
  return { background: `linear-gradient(135deg, ${conf.g[0]}, ${conf.g[1]})` }
}

export function gameMark(game) {
  return (GAMES[game] || { mk: 'VX' }).mk
}

export function priceText(p) {
  if (p.type === 'RENT') return money(p.rentDay) + '/天'
  if (p.type === 'BOTH') return money(p.price) + ' 起 · ' + money(p.rentDay) + '/天'
  return money(p.price)
}
