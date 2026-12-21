const SHANGHAI_TIME_ZONE = 'Asia/Shanghai'
const DATE_TIME_PATTERN = /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/

const dateTimeFormatter = new Intl.DateTimeFormat('en-CA', {
  timeZone: SHANGHAI_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
})

/** 按契约把时间格式化为 yyyy-MM-dd HH:mm:ss（Asia/Shanghai）。 */
export function formatDateTime(date) {
  const parts = Object.fromEntries(
    dateTimeFormatter.formatToParts(date).map((part) => [part.type, part.value]),
  )
  return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}:${parts.second}`
}

/**
 * 解析契约格式的时间（Asia/Shanghai 本地时间）。
 * 格式或日期不合法时返回 null。
 */
export function parseDateTime(value) {
  if (typeof value !== 'string' || !DATE_TIME_PATTERN.test(value)) return null
  const [datePart, timePart] = value.split(' ')
  const [year, month, day] = datePart.split('-').map(Number)
  const [hour, minute, second] = timePart.split(':').map(Number)
  if (
    hour > 23 ||
    minute > 59 ||
    second > 59 ||
    month < 1 ||
    month > 12 ||
    day < 1 ||
    day > 31
  ) {
    return null
  }
  // Asia/Shanghai 固定 UTC+8，没有夏令时。
  const date = new Date(
    Date.UTC(year, month - 1, day, hour - 8, minute, second),
  )
  if (Number.isNaN(date.getTime())) return null
  return formatDateTime(date) === value ? date : null
}
