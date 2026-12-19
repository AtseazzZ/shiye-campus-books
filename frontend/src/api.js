export async function api(path, data, account) {
  const options =
    data === undefined
      ? {}
      : {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', 'X-Account': String(account || '') },
          body: JSON.stringify(data),
        }
  const response = await fetch('/api/' + path, { ...options, cache: 'no-store' })
  const result = await response.json().catch(() => null)
  if (!response.ok || !result) {
    const error = new Error(result?.message || '请求失败，请检查本地服务并重试。')
    error.status = response.status
    throw error
  }
  return result
}
export const money = (value) => Number(value).toFixed(2).replace(/\.00$/, '')
export const date = (value) => value?.replace('T', ' ').slice(0, 16)
export const nick = (user) => user?.name?.slice(-1)
export const tint = (user) => ['#ead4a4', '#f6d6bc', '#c8dfec', '#e5d6eb', '#d6e6c5'][(user?.id || 1) - 1]

export async function compress(file) {
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type) || file.size > 10485760)
    throw new Error('请选择不超过 10 MB 的 JPG、PNG 或 WebP 图片。')
  const bitmap = await createImageBitmap(file).catch(() => {
    throw new Error('无法读取图片，请换一张。')
  })
  const canvas = document.createElement('canvas')
  const scale = Math.min(1, 840 / Math.max(bitmap.width, bitmap.height))
  canvas.width = Math.max(1, Math.round(bitmap.width * scale))
  canvas.height = Math.max(1, Math.round(bitmap.height * scale))
  const ctx = canvas.getContext('2d')
  ctx.fillStyle = 'white'
  ctx.fillRect(0, 0, canvas.width, canvas.height)
  ctx.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
  bitmap.close()
  return canvas.toDataURL('image/jpeg', 0.83)
}
