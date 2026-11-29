// Chuyển icon Lucide (cùng bộ icon với bản web) sang VectorDrawable để Android dùng trực tiếp, không cần thư viện icon nặng.
import fs from 'node:fs'
const ICONS = ['hourglass','notebook-text','chart-column','settings','plus','pencil','trash-2','rotate-ccw','search','sliders-horizontal','x','check','save','copy','chevron-left','chevron-right','chevron-down','sun','moon','monitor','palette','languages','case-sensitive','database','download','upload','info','log-out','user','calendar-days','trending-up','clock','wifi-off','arrow-up-down','flame','sparkles','bot','external-link','sun-moon','notebook-pen','calendar','type','circle-alert','circle-check','triangle-alert','log-in','chart-pie','shield-check','cloud-check','file-down','file-up','list-filter','filter-x','eraser','arrow-up','arrow-down','refresh-cw','smartphone','swatch-book']
const n = (v) => Number(v)
const f = (v) => String(+v.toFixed(3))

function rect(a) {
  const x = n(a.x || 0), y = n(a.y || 0), w = n(a.width), h = n(a.height)
  let rx = a.rx !== undefined ? n(a.rx) : (a.ry !== undefined ? n(a.ry) : 0)
  let ry = a.ry !== undefined ? n(a.ry) : rx
  if (!rx && !ry) return `M${f(x)} ${f(y)}H${f(x + w)}V${f(y + h)}H${f(x)}Z`
  return `M${f(x + rx)} ${f(y)}H${f(x + w - rx)}A${f(rx)} ${f(ry)} 0 0 1 ${f(x + w)} ${f(y + ry)}V${f(y + h - ry)}A${f(rx)} ${f(ry)} 0 0 1 ${f(x + w - rx)} ${f(y + h)}H${f(x + rx)}A${f(rx)} ${f(ry)} 0 0 1 ${f(x)} ${f(y + h - ry)}V${f(y + ry)}A${f(rx)} ${f(ry)} 0 0 1 ${f(x + rx)} ${f(y)}Z`
}
const circle = (a) => { const cx = n(a.cx), cy = n(a.cy), r = n(a.r); return `M${f(cx - r)} ${f(cy)}A${f(r)} ${f(r)} 0 1 0 ${f(cx + r)} ${f(cy)}A${f(r)} ${f(r)} 0 1 0 ${f(cx - r)} ${f(cy)}Z` }
const ellipse = (a) => { const cx = n(a.cx), cy = n(a.cy), rx = n(a.rx), ry = n(a.ry); return `M${f(cx - rx)} ${f(cy)}A${f(rx)} ${f(ry)} 0 1 0 ${f(cx + rx)} ${f(cy)}A${f(rx)} ${f(ry)} 0 1 0 ${f(cx - rx)} ${f(cy)}Z` }
const line = (a) => `M${a.x1} ${a.y1}L${a.x2} ${a.y2}`
const poly = (a, close) => { const p = a.points.trim().split(/[\s,]+/); let d = `M${p[0]} ${p[1]}`; for (let i = 2; i < p.length; i += 2) d += `L${p[i]} ${p[i + 1]}`; return d + (close ? 'Z' : '') }

fs.mkdirSync('out/drawable', { recursive: true })
let ok = 0
for (const name of ICONS) {
  const svg = fs.readFileSync(`node_modules/lucide-static/icons/${name}.svg`, 'utf8')
  const paths = []
  for (const m of svg.matchAll(/<(path|circle|rect|line|polyline|polygon|ellipse)\b([^>]*?)\/?>/g)) {
    const attrs = {}
    for (const a of m[2].matchAll(/([\w-]+)="([^"]*)"/g)) attrs[a[1]] = a[2]
    const d = { path: () => attrs.d, circle: () => circle(attrs), rect: () => rect(attrs), line: () => line(attrs), polyline: () => poly(attrs, false), polygon: () => poly(attrs, true), ellipse: () => ellipse(attrs) }[m[1]]()
    paths.push(d)
  }
  if (!paths.length) throw new Error('không có path: ' + name)
  const xml = `<?xml version="1.0" encoding="utf-8"?>
<!-- Lucide "${name}" (ISC License, https://lucide.dev) -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
${paths.map((d) => `    <path
        android:pathData="${d}"
        android:strokeColor="#FF000000"
        android:strokeWidth="2"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />`).join('\n')}
</vector>
`
  fs.writeFileSync(`out/drawable/ic_${name.replace(/-/g, '_')}.xml`, xml)
  ok++
}
console.log('icons:', ok)
