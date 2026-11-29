import en from './i18n/en.mjs'
import vi from './i18n/vi.mjs'
import fs from 'node:fs'

const DENY = /^(exportDoc|settings\.install|common\.(openCommandPalette|commandPalettePlaceholder|noPagesFound|quickSearch|exportFormats))/
const snake = (s) => s.replace(/([a-z0-9])([A-Z])/g, '$1_$2').toLowerCase()

function flatten(obj, prefix = '', out = {}) {
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k
    if (typeof v === 'string') out[key] = v
    else if (v && typeof v === 'object' && !Array.isArray(v)) flatten(v, key, out)
  }
  return out
}
const fe = flatten(en), fv = flatten(vi)
const missing = Object.keys(fe).filter((k) => !(k in fv)).concat(Object.keys(fv).filter((k) => !(k in fe)))
if (missing.length) { console.error('Key không khớp en/vi:', missing); process.exit(1) }

const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/"/g, '\\"')
  .replace(/^([@?])/, '\\$1').replace(/\n/g, '\\n')

const meta = {}
function toXml(dict) {
  const lines = []
  for (const [key, val] of Object.entries(dict)) {
    if (DENY.test(key)) continue
    if (val.includes('%')) throw new Error('% trong chuỗi ' + key)
    const names = []
    const text = val.replace(/\{(\w+)\}/g, (_, n) => { if (!names.includes(n)) names.push(n); return `%${names.indexOf(n) + 1}$s` })
    const name = key.split('.').map(snake).join('_')
    if (names.length) meta[name] = names
    lines.push(`    <string name="${name}">${esc(text).replace(/%(\d)\\\$s/g, '%$1$$s')}</string>`)
  }
  return lines
}
const header = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Sinh tự động từ src/i18n của bản web bằng scripts/gen-strings.mjs. Không sửa tay: sửa file i18n rồi chạy lại. -->\n<resources>\n'
fs.mkdirSync('out/values', { recursive: true }); fs.mkdirSync('out/values-vi', { recursive: true })
fs.writeFileSync('out/values/strings.xml', header + toXml(fe).join('\n') + '\n</resources>\n')
fs.writeFileSync('out/values-vi/strings.xml', header + toXml(fv).join('\n') + '\n</resources>\n')
fs.writeFileSync('out/string-params.json', JSON.stringify(meta, null, 1))
console.log('strings:', Object.keys(fe).filter((k) => !DENY.test(k)).length, ' có tham số:', Object.keys(meta).length)
console.log(JSON.stringify(meta))
