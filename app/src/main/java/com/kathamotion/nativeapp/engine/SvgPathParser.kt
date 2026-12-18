package com.kathamotion.nativeapp.engine

import android.graphics.Path
import android.util.LruCache

/**
 * Lightweight, zero-dependency SVG path `d` parser for Android Canvas.
 * Supports M/m, L/l, H/h, V/v, Q/q, C/c, Z/z commands with LRU caching
 * so 60 FPS playback allocates zero Path objects per frame.
 */
object SvgPathParser {
    private val cache = LruCache<String, Path>(256)

    fun parse(d: String): Path {
        if (d.isBlank()) return Path()
        cache.get(d)?.let { return it }

        val path = Path()
        val tokens = tokenize(d)
        var i = 0
        var cmd = ' '
        var curX = 0f
        var curY = 0f
        var startX = 0f
        var startY = 0f

        fun nextFloat(): Float {
            if (i >= tokens.size) return 0f
            return tokens[i++].toFloatOrNull() ?: 0f
        }

        fun hasNumber(): Boolean {
            if (i >= tokens.size) return false
            val t = tokens[i]
            return t.isNotEmpty() && (t[0].isDigit() || t[0] == '-' || t[0] == '+' || t[0] == '.')
        }

        while (i < tokens.size) {
            val tok = tokens[i]
            if (tok.length == 1 && tok[0].isLetter()) {
                cmd = tok[0]
                i++
            }
            when (cmd) {
                'M' -> {
                    val x = nextFloat()
                    val y = nextFloat()
                    path.moveTo(x, y)
                    curX = x; curY = y; startX = x; startY = y
                    cmd = 'L'
                }
                'm' -> {
                    val dx = nextFloat()
                    val dy = nextFloat()
                    curX += dx; curY += dy
                    path.moveTo(curX, curY)
                    startX = curX; startY = curY
                    cmd = 'l'
                }
                'L' -> {
                    val x = nextFloat()
                    val y = nextFloat()
                    path.lineTo(x, y)
                    curX = x; curY = y
                }
                'l' -> {
                    val dx = nextFloat()
                    val dy = nextFloat()
                    curX += dx; curY += dy
                    path.lineTo(curX, curY)
                }
                'H' -> {
                    val x = nextFloat()
                    path.lineTo(x, curY)
                    curX = x
                }
                'h' -> {
                    val dx = nextFloat()
                    curX += dx
                    path.lineTo(curX, curY)
                }
                'V' -> {
                    val y = nextFloat()
                    path.lineTo(curX, y)
                    curY = y
                }
                'v' -> {
                    val dy = nextFloat()
                    curY += dy
                    path.lineTo(curX, curY)
                }
                'Q' -> {
                    val x1 = nextFloat(); val y1 = nextFloat()
                    val x = nextFloat(); val y = nextFloat()
                    path.quadTo(x1, y1, x, y)
                    curX = x; curY = y
                }
                'q' -> {
                    val dx1 = nextFloat(); val dy1 = nextFloat()
                    val dx = nextFloat(); val dy = nextFloat()
                    path.quadTo(curX + dx1, curY + dy1, curX + dx, curY + dy)
                    curX += dx; curY += dy
                }
                'C' -> {
                    val x1 = nextFloat(); val y1 = nextFloat()
                    val x2 = nextFloat(); val y2 = nextFloat()
                    val x = nextFloat(); val y = nextFloat()
                    path.cubicTo(x1, y1, x2, y2, x, y)
                    curX = x; curY = y
                }
                'c' -> {
                    val dx1 = nextFloat(); val dy1 = nextFloat()
                    val dx2 = nextFloat(); val dy2 = nextFloat()
                    val dx = nextFloat(); val dy = nextFloat()
                    path.cubicTo(
                        curX + dx1, curY + dy1,
                        curX + dx2, curY + dy2,
                        curX + dx, curY + dy
                    )
                    curX += dx; curY += dy
                }
                'Z', 'z' -> {
                    path.close()
                    curX = startX; curY = startY
                    cmd = ' '
                }
                else -> {
                    if (hasNumber()) i++ else i++
                }
            }
        }

        cache.put(d, path)
        return path
    }

    private fun tokenize(d: String): List<String> {
        val out = ArrayList<String>(32)
        val n = d.length
        var i = 0
        while (i < n) {
            val c = d[i]
            when {
                c.isWhitespace() || c == ',' -> i++
                c.isLetter() -> {
                    out.add(c.toString())
                    i++
                }
                c == '-' || c == '+' || c == '.' || c.isDigit() -> {
                    val start = i
                    if (c == '-' || c == '+') i++
                    var seenDot = (c == '.')
                    if (seenDot) i++
                    while (i < n) {
                        val ch = d[i]
                        if (ch.isDigit()) {
                            i++
                        } else if (ch == '.' && !seenDot) {
                            seenDot = true
                            i++
                        } else {
                            break
                        }
                    }
                    out.add(d.substring(start, i))
                }
                else -> i++
            }
        }
        return out
    }
}
