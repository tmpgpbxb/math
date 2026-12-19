import io
p = r"C:\goupibxb\mathapp\site\web\app.js"
s = io.open(p, encoding="utf-8").read()
s = s.replace("      const P = pal();\n      const blue = { color: P.main, width: 2.4, dash: [] };\n      const aux = { color: P.aux, width: 2, dash: [7, 5] };",
              "      const palC = pal();\n      const blue = { color: palC.main, width: 2.4, dash: [] };\n      const aux = { color: palC.aux, width: 2, dash: [7, 5] };")
s = s.replace("        ctx.fillStyle = P.accent;\n        ctx.fillText('S='", "        ctx.fillStyle = palC.accent;\n        ctx.fillText('S='")
s = s.replace("        ctx.strokeStyle = P.accent; ctx.lineWidth = 1.8; ctx.stroke();\n        ctx.fillStyle = P.accent;",
              "        ctx.strokeStyle = palC.accent; ctx.lineWidth = 1.8; ctx.stroke();\n        ctx.fillStyle = palC.accent;")
io.open(p, "w", encoding="utf-8", newline="\n").write(s)
print("fixed", "const palC = pal();" in s, "P.main" in s)
