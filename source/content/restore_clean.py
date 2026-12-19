import shutil, os
B = r"C:\goupibxb\mathapp\content\pre_clean"
S = r"C:\goupibxb\mathapp\site\data"
for k in ["7a","7b","8a","8b","9a","9b"]:
    shutil.copy2(os.path.join(B, "booktext_%s.json" % k), os.path.join(S, "booktext", k + ".json"))
    shutil.copy2(os.path.join(B, "bookchapters_%s.json" % k), os.path.join(S, "bookchapters", k + ".json"))
shutil.copy2(os.path.join(B, "exercises.json"), os.path.join(S, "exercises.json"))
shutil.copy2(os.path.join(B, "answers.json"), os.path.join(S, "answers.json"))
print("restored")
