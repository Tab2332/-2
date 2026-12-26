export const AVATARS = [
  { key: 'robot', emoji: '🤖', bg: '#e3eaff', label: '机器人' },
  { key: 'fox', emoji: '🦊', bg: '#ffebd6', label: '小狐狸' },
  { key: 'cat', emoji: '🐱', bg: '#fff3c4', label: '小猫' },
  { key: 'panda', emoji: '🐼', bg: '#e5f1ea', label: '熊猫' },
  { key: 'tiger', emoji: '🐯', bg: '#ffe6cc', label: '老虎' },
  { key: 'bear', emoji: '🐻', bg: '#f1e6da', label: '小熊' },
  { key: 'astronaut', emoji: '🚀', bg: '#e7e3ff', label: '宇航员' },
  { key: 'lion', emoji: '🦁', bg: '#fff0c2', label: '狮子' },
  { key: 'koala', emoji: '🐨', bg: '#e4eef5', label: '考拉' },
  { key: 'frog', emoji: '🐸', bg: '#e3f6e4', label: '青蛙' },
  { key: 'cool', emoji: '😎', bg: '#ffe4e8', label: '酷盖' },
  { key: 'headset', emoji: '🎧', bg: '#1f49f2', color: '#ffffff', label: '客服' }
]

export function avatarOf(key) {
  return AVATARS.find((a) => a.key === key) || AVATARS[0]
}

export const ORDER_STATUS = {
  0: { label: '待支付', tone: 'warn' },
  1: { label: '待审核', tone: 'violet' },
  2: { label: '租赁中', tone: 'info' },
  3: { label: '待归还', tone: 'warn' },
  4: { label: '已完成', tone: 'success' },
  5: { label: '已取消', tone: 'muted' },
  6: { label: '已拒绝', tone: 'danger' }
}

export const TICKET_TYPES = {
  1: { label: '租机咨询', icon: '💬' },
  2: { label: '故障报修', icon: '🔧' },
  3: { label: '服务投诉', icon: '📣' },
  4: { label: '产品建议', icon: '💡' }
}

export const TICKET_STATUS = {
  0: { label: '待处理', tone: 'warn' },
  1: { label: '已回复', tone: 'info' },
  2: { label: '已关闭', tone: 'muted' }
}

export const MAINTENANCE_TYPES = {
  1: { label: '定期保养', tone: 'info' },
  2: { label: '故障维修', tone: 'danger' },
  3: { label: '清洁消毒', tone: 'success' }
}

export const PAY_BIZ_TYPES = {
  1: { label: '订单支付', tone: 'info' },
  2: { label: '续租支付', tone: 'violet' },
  3: { label: '退款', tone: 'danger' }
}

export const PAY_TYPES = {
  ALIPAY: '支付宝',
  WECHAT: '微信支付',
  REFUND: '原路退回'
}

export const PAY_STATUS = {
  0: { label: '待支付', tone: 'warn' },
  1: { label: '成功', tone: 'success' },
  2: { label: '已关闭', tone: 'muted' }
}

export const IMAGE_PRESETS = Array.from({ length: 12 }, (_, i) => `/images/pc-${String(i + 1).padStart(2, '0')}.svg`)

export const SORT_OPTIONS = [
  { value: 'default', label: '综合推荐' },
  { value: 'hot', label: '人气最高' },
  { value: 'rating', label: '评分最高' },
  { value: 'priceAsc', label: '租金从低到高' },
  { value: 'priceDesc', label: '租金从高到低' },
  { value: 'newest', label: '最新上架' }
]
