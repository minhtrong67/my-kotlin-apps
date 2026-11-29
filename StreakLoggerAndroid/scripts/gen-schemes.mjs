// Sinh bảng màu Material 3 (SchemeVibrant) từ CÙNG thư viện và CÙNG seed với bản web (src/theme/palette.js),
// để màu trên Android khớp từng mã hex với web. Kết quả ghi ra SeedSchemes.kt.
import {
  Blend, Hct, MaterialDynamicColors as M, SchemeVibrant, TonalPalette, argbFromHex, hexFromArgb,
} from '@material/material-color-utilities'
import fs from 'node:fs'

const SEEDS = [
  ['violet', '#7C3AED'], ['red', '#F44336'], ['pink', '#E91E63'], ['purple', '#9C27B0'],
  ['deepPurple', '#673AB7'], ['indigo', '#3F51B5'], ['blue', '#2196F3'], ['lightBlue', '#03A9F4'],
  ['cyan', '#00BCD4'], ['teal', '#009688'], ['green', '#4CAF50'], ['lightGreen', '#8BC34A'],
  ['lime', '#CDDC39'], ['yellow', '#FFEB3B'], ['amber', '#FFC107'], ['orange', '#FF9800'],
  ['deepOrange', '#FF5722'], ['brown', '#795548'], ['blueGrey', '#607D8B'],
]

const ROLES = {
  primary: M.primary, onPrimary: M.onPrimary, primaryContainer: M.primaryContainer,
  onPrimaryContainer: M.onPrimaryContainer, inversePrimary: M.inversePrimary,
  secondary: M.secondary, onSecondary: M.onSecondary, secondaryContainer: M.secondaryContainer,
  onSecondaryContainer: M.onSecondaryContainer,
  tertiary: M.tertiary, onTertiary: M.onTertiary, tertiaryContainer: M.tertiaryContainer,
  onTertiaryContainer: M.onTertiaryContainer,
  background: M.background, onBackground: M.onBackground,
  surface: M.surface, onSurface: M.onSurface, surfaceVariant: M.surfaceVariant,
  onSurfaceVariant: M.onSurfaceVariant, surfaceTint: M.surfaceTint,
  inverseSurface: M.inverseSurface, inverseOnSurface: M.inverseOnSurface,
  error: M.error, onError: M.onError, errorContainer: M.errorContainer, onErrorContainer: M.onErrorContainer,
  outline: M.outline, outlineVariant: M.outlineVariant, scrim: M.scrim,
  surfaceBright: M.surfaceBright, surfaceDim: M.surfaceDim,
  surfaceContainer: M.surfaceContainer, surfaceContainerHigh: M.surfaceContainerHigh,
  surfaceContainerHighest: M.surfaceContainerHighest, surfaceContainerLow: M.surfaceContainerLow,
  surfaceContainerLowest: M.surfaceContainerLowest,
}

const SEMANTIC_SEEDS = { success: '#2E7D32', warning: '#F9A825', info: '#0288D1' }

function semantic(seedArgb, dark) {
  const out = {}
  for (const [name, hex] of Object.entries(SEMANTIC_SEEDS)) {
    const h = Hct.fromInt(Blend.harmonize(argbFromHex(hex), seedArgb))
    const p = TonalPalette.fromHueAndChroma(h.hue, 52)
    const pick = (l, d) => hexFromArgb(p.tone(dark ? d : l))
    out[name] = pick(40, 80)
    out[`on${name[0].toUpperCase()}${name.slice(1)}`] = pick(100, 20)
    out[`${name}Container`] = pick(90, 30)
    out[`on${name[0].toUpperCase()}${name.slice(1)}Container`] = pick(10, 90)
  }
  return out
}

const k = (hex) => `Color(0xFF${hex.slice(1).toUpperCase()})`

function scheme(seedHex, dark) {
  const seed = argbFromHex(seedHex)
  const s = new SchemeVibrant(Hct.fromInt(seed), dark, 0)
  const lines = Object.entries(ROLES).map(([n, r]) => `            ${n} = ${k(hexFromArgb(r.getArgb(s)))},`)
  return {
    cs: `${dark ? 'darkColorScheme' : 'lightColorScheme'}(\n${lines.join('\n')}\n        )`,
    sem: `SemanticColors(\n${Object.entries(semantic(seed, dark)).map(([n, v]) => `            ${n} = ${k(v)},`).join('\n')}\n        )`,
  }
}

let kt = `// FILE ĐƯỢC SINH TỰ ĐỘNG bởi scripts/gen-schemes.mjs. Không sửa tay.
// Nguồn: @material/material-color-utilities (SchemeVibrant) cùng seed với bản web, nên màu khớp từng mã hex.
package com.minhtrong67.streaklogger.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal class SeedPalette(
    val light: ColorScheme,
    val dark: ColorScheme,
    val lightSemantic: SemanticColors,
    val darkSemantic: SemanticColors,
)

/** Bảng màu dựng sẵn cho 19 màu chủ đề. Tra theo khóa, ví dụ "violet". */
internal object SeedSchemes {
    private val cache = HashMap<String, SeedPalette>()

    fun get(key: String): SeedPalette = cache.getOrPut(key) {
        when (key) {
${SEEDS.map(([key]) => `            "${key}" -> ${key}()`).join('\n')}
            else -> violet()
        }
    }

`
for (const [key, hex] of SEEDS) {
  const l = scheme(hex, false), d = scheme(hex, true)
  kt += `    private fun ${key}() = SeedPalette(
        light = ${l.cs},
        dark = ${d.cs},
        lightSemantic = ${l.sem},
        darkSemantic = ${d.sem},
    )

`
}
kt += '}\n'
fs.writeFileSync('SeedSchemes.kt', kt)
console.log('ok', kt.length, 'bytes')
// In ra vài giá trị để đối chiếu với bản web.
const v = new SchemeVibrant(Hct.fromInt(argbFromHex('#7C3AED')), false, 0)
console.log('violet light primary', hexFromArgb(M.primary.getArgb(v)), 'primaryContainer', hexFromArgb(M.primaryContainer.getArgb(v)))
