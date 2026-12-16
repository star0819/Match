/**
 * 将后端逗号拼接的技能字符串拆分为去空数组
 */
export function splitSkills(skills: string | null | undefined): string[] {
  if (!skills) return []
  return skills
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

/**
 * 格式化后端 LocalDateTime 字符串（如 2026-12-20T14:30:00）为易读格式
 */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—'
  const normalized = value.replace('T', ' ')
  const dotIdx = normalized.indexOf('.')
  const base = dotIdx > 0 ? normalized.slice(0, dotIdx) : normalized
  return base.length >= 16 ? base.slice(0, 16) : base
}

/**
 * 根据匹配得分返回对应色值
 */
export function scoreColor(score: number): string {
  if (score >= 80) return '#16a34a'
  if (score >= 60) return '#2563eb'
  if (score >= 40) return '#d97706'
  return '#dc2626'
}

/**
 * 截取简历正文摘要用于卡片展示
 */
export function summarizeText(text: string | null | undefined, maxLength = 120): string {
  if (!text) return ''
  const compact = text.replace(/\s+/g, ' ').trim()
  if (compact.length <= maxLength) return compact
  return `${compact.slice(0, maxLength)}...`
}
