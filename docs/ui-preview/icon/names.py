from playwright.sync_api import sync_playwright
import os
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={"width":1400,"height":1000}, device_scale_factor=2)
    pg.goto("file://"+os.path.abspath("names.html"))
    pg.wait_for_timeout(400)
    pg.screenshot(path="names.png")
    b.close()
print("ok")
