/**
 * 把后端返回的 Blob 存成本地文件。
 * 文件名在服务端用 Content-Disposition 设置了，这里由调用方显式传入更好控制。
 */
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  // 立刻 revoke 在部分浏览器会打断下载，延迟一点
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

/** yyyyMMdd，用于导出文件名 */
export function todayStamp() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}${p(d.getMonth() + 1)}${p(d.getDate())}`
}
