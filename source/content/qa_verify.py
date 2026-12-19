import json, io
pr = json.load(io.open(r"C:\goupibxb\mathapp\site\data\problems.json", encoding="utf-8"))
kn = json.load(io.open(r"C:\goupibxb\mathapp\site\data\knowledge.json", encoding="utf-8"))
out = []
for q in pr["questions"]:
    if q["q"].startswith("方程 2x + 3y") or q["q"].startswith("计算：√2") or q["q"].startswith("下列条件中能判定两个直角"):
        out.append("PR: %s | %s | ans=%d" % (q["q"], q["options"], q["answer"]))
for g in kn["grades"]:
    for c in g["chapters"]:
        if (g["grade"], c["title"]) in [("七年级下册","第三章 概率初步"),("七年级下册","第四章 三角形"),("八年级上册","第一章 勾股定理"),("八年级下册","第五章 分式与分式方程"),("九年级上册","第五章 二次函数")]:
            out.append("%s/%s: %s" % (g["grade"], c["title"], [(e["q"], e["options"], e["answer"]) for e in c["exercises"]]))
        if g["grade"]=="八年级下册" and c["title"]=="第四章 因式分解":
            out.append("因式分解 has typo: %s" % ("提，公因式法" in c["content"]))
io.open(r"C:\goupibxb\mathapp\content\qa_verify.txt","w",encoding="utf-8").write("\n".join(out))
print("ok")
