// 展示格式化工具（金额分->元、时长秒->可读文案）

// 分转元展示（99.00 -> 99，19.90 -> 19.9）
export function fenToYuan(fen) {
  if (fen == null) return ''
  return (fen / 100).toFixed(2).replace(/\.?0+$/, '')
}

// 秒转「x小时y分钟」
export function formatDuration(seconds) {
  if (!seconds) return '0分钟'
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.round((seconds % 3600) / 60)
  if (hours > 0) {
    return minutes > 0 ? `${hours}小时${minutes}分钟` : `${hours}小时`
  }
  return `${minutes}分钟`
}
