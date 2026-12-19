# -*- coding: utf-8 -*-
"""Insert partner (绿化带食品供应无限公司) sections into official + recruitment sites."""
import io
import os
import shutil

PARTNER = r"C:\goupibxb\mathapp\content\partner"
GP = r"C:\goupibxb\gpbxb\index.html"
ZS = r"C:\goupibxb\zhaosheng-main\index.html"
GP_ASSETS = r"C:\goupibxb\gpbxb\assets"
ZS_ASSETS = r"C:\goupibxb\zhaosheng-main\assets"

for d in (GP_ASSETS, ZS_ASSETS):
    os.makedirs(d, exist_ok=True)
    for f in ("logo-greenbelt.svg", "meal-tray.jpg", "horse.jpg"):
        shutil.copy2(os.path.join(PARTNER, f), os.path.join(d, f))

CSS = """
<style id="partner-styles">
.partner-card { padding: 22px; }
.partner-head { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; }
.partner-logo { width: 76px; height: 76px; object-fit: contain; background: #fff; border-radius: 16px; padding: 8px; border: 1px solid var(--md-sys-color-outline-variant); }
.partner-id { flex: 1 1 220px; }
.partner-id h3 { margin: 0 0 4px; font-size: 1.15rem; }
.partner-en { font-size: .78rem; letter-spacing: .05em; color: var(--md-sys-color-on-surface-variant); }
.partner-btn { text-decoration: none; white-space: nowrap; }
.partner-desc { margin: 14px 0 10px; line-height: 1.75; }
.partner-tags { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; }
.partner-gallery { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px; }
.partner-gallery figure { margin: 0; background: var(--md-sys-color-surface-container-low, #eef2f9); border-radius: 16px; overflow: hidden; border: 1px solid var(--md-sys-color-outline-variant); }
.partner-gallery img { width: 100%; height: 170px; object-fit: cover; display: block; }
.partner-gallery figcaption { padding: 8px 12px; font-size: .8rem; color: var(--md-sys-color-on-surface-variant); }
.partner-note { margin: 12px 0 0; font-size: .78rem; color: var(--md-sys-color-on-surface-variant); }
@media (max-width: 560px) { .partner-gallery img { height: 140px; } .partner-btn { width: 100%; justify-content: center; } }
</style>
"""

GP_SECTION = """
<section class="surface" id="partner">
  <div class="wrap">
    <div class="sec-title reveal">
      <h2>合作伙伴</h2>
      <div class="sub">一个负责把学生喂饱，一个负责把大马喂饱</div>
    </div>
    <div class="md-card partner-card reveal">
      <div class="partner-head">
        <img class="partner-logo" src="assets/logo-greenbelt.svg" alt="绿化带食品供应无限公司 Logo" loading="lazy">
        <div class="partner-id">
          <h3>绿化带食品供应无限公司</h3>
          <div class="partner-en">GREENBELT FOODS ∞ · 自公元前 2070 年 · 城市绿化带的源头公司</div>
        </div>
        <a class="btn-filled partner-btn ripple" href="https://tmpgpbxb.github.io/lvhuadai/" target="_blank" rel="noopener">访问合作伙伴官网 ↗</a>
      </div>
      <p class="partner-desc">狗屁补习班的战略合作伙伴。我们专攻初中数学，他们专供绿化带：<strong>学生餐</strong>里的绿化带菜品、<strong>大马</strong>的专供口粮、课间加餐联名盒，以及大马接送能量站，都由合作伙伴提供。双方本着“量大管饱、课间加餐”的原则，建立了长期（且离谱）的合作关系。</p>
      <div class="partner-tags">
        <span class="tag">学生餐 · 荤素搭配</span>
        <span class="tag">大马饲料 · 甲方自费</span>
        <span class="tag">课间加餐盒 · 3 锅盔 / 盒</span>
        <span class="tag">大马接送能量站</span>
      </div>
      <div class="partner-gallery">
        <figure>
          <img src="assets/meal-tray.jpg" alt="学生餐：锅盔、米饭、肚皮肉、绿化带和绿色饮品" loading="lazy">
          <figcaption>学生餐：肉类（肚皮）+ 米面（锅盔）+ 饮品（马尿）+ 绿化带</figcaption>
        </figure>
        <figure>
          <img src="assets/horse.jpg" alt="大马在草地上吃草" loading="lazy">
          <figcaption>大马：狗屁补习班唯一指定接送用交通工具，口粮由合作伙伴专供</figcaption>
        </figure>
      </div>
      <p class="partner-note">注：双方均为虚构恶搞设定，不存在真实业务；绿化带不是食品，请勿当真。</p>
    </div>
  </div>
</section>
"""

ZS_SECTION = """
<section class="surface" id="partner">
  <div class="wrap">
    <div class="sec-title reveal">
      <h2>后勤保障 · 合作伙伴</h2>
      <div class="sub">学生只管努力，吃饭交给狗屁补习班和绿化带食品</div>
    </div>
    <div class="md-card partner-card reveal">
      <div class="partner-head">
        <img class="partner-logo" src="assets/logo-greenbelt.svg" alt="绿化带食品供应无限公司 Logo" loading="lazy">
        <div class="partner-id">
          <h3>绿化带食品供应无限公司</h3>
          <div class="partner-en">GREENBELT FOODS ∞ · 战略合作伙伴 · 量大管饱</div>
        </div>
        <a class="btn-filled partner-btn ripple" href="https://tmpgpbxb.github.io/lvhuadai/" target="_blank" rel="noopener">访问合作伙伴官网 ↗</a>
      </div>
      <p class="partner-desc">报名狗屁补习班，附带的早中午餐和课间加餐由战略合作伙伴供应：<strong>学生餐</strong>有肉类（肚皮）、米面（锅盔）、饮品（马尿），此外还负责提供绿化带作为菜品，保证学生“荤素搭配、草本加持”；<strong>大马</strong>接送的口粮也由该公司按“绿化带包围大马”方针专供（合约规定甲方自费）。课间加餐盒为双方联名：肚皮、锅盔、饮品加绿化带，课间十分钟，能量一整节。</p>
      <div class="partner-tags">
        <span class="tag">学生餐 · 荤素搭配</span>
        <span class="tag">大马饲料 · 甲方自费</span>
        <span class="tag">课间加餐盒 · 3 锅盔 / 盒</span>
        <span class="tag">大马接送能量站</span>
      </div>
      <div class="partner-gallery">
        <figure>
          <img src="assets/meal-tray.jpg" alt="学生餐：锅盔、米饭、肚皮肉、绿化带和绿色饮品" loading="lazy">
          <figcaption>学生餐：肉类（肚皮）+ 米面（锅盔）+ 饮品（马尿）+ 绿化带</figcaption>
        </figure>
        <figure>
          <img src="assets/horse.jpg" alt="大马在草地上吃草" loading="lazy">
          <figcaption>大马：狗屁补习班唯一指定接送用交通工具，口粮由合作伙伴专供</figcaption>
        </figure>
      </div>
      <p class="partner-note">注：以上均为虚构恶搞设定，不存在真实业务、收费或报名；绿化带不是食品，请勿当真。</p>
    </div>
  </div>
</section>
"""


def patch(path, nav_anchor, section, related_old, related_new, label):
    s = io.open(path, encoding="utf-8").read()
    nav = '<a href="#partner"><span class="material-symbols-rounded" aria-hidden="true">handshake</span>合作伙伴</a>'
    if nav_anchor not in s:
        print("MISS nav anchor", label)
    elif nav not in s:
        s = s.replace(nav_anchor, nav_anchor + "\n      " + nav, 1)
        print(label, "nav added")
    if "</main>" not in s:
        print("MISS </main>", label)
    elif 'id="partner"' not in s:
        s = s.replace("</main>", section + "\n</main>", 1)
        print(label, "section added")
    if related_old in s:
        s = s.replace(related_old, related_new, 1)
        print(label, "footer link added")
    else:
        print("MISS related", label)
    if 'id="partner-styles"' not in s:
        s = s.replace("</body>", CSS + "\n</body>", 1)
        print(label, "styles added")
    io.open(path, "w", encoding="utf-8", newline="\n").write(s)


gp_nav = '<a href="#pricing"><span class="material-symbols-rounded" aria-hidden="true">payments</span>价格</a>'
gp_rel_old = '<a href="https://tmpgpbxb.github.io/math/" style="color:var(--md-sys-color-primary);font-weight:600">狗屁数学（网页版 / 下载）</a></p>'
gp_rel_new = '<a href="https://tmpgpbxb.github.io/math/" style="color:var(--md-sys-color-primary);font-weight:600">狗屁数学（网页版 / 下载）</a> · <a href="https://tmpgpbxb.github.io/lvhuadai/" style="color:var(--md-sys-color-primary);font-weight:600">绿化带食品（合作伙伴）</a></p>'
patch(GP, gp_nav, GP_SECTION, gp_rel_old, gp_rel_new, "gpbxb")

zs_nav = '<a href="#faq"><span class="material-symbols-rounded" aria-hidden="true">help</span>常见问题</a>'
zs_rel_old = '<a href="https://tmpgpbxb.github.io/math/" style="color:var(--md-sys-color-primary);font-weight:600">狗屁数学（网页版 / 下载）</a></p>'
zs_rel_new = '<a href="https://tmpgpbxb.github.io/math/" style="color:var(--md-sys-color-primary);font-weight:600">狗屁数学（网页版 / 下载）</a> · <a href="https://tmpgpbxb.github.io/lvhuadai/" style="color:var(--md-sys-color-primary);font-weight:600">绿化带食品（合作伙伴）</a></p>'
patch(ZS, zs_nav, ZS_SECTION, zs_rel_old, zs_rel_new, "zhaosheng")
print("done")
