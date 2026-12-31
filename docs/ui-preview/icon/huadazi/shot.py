from playwright.sync_api import sync_playwright
import os
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={"width":1500,"height":720}, device_scale_factor=2)
    pg.goto("file://"+os.path.abspath("grid.html"))
    pg.wait_for_timeout(500)
    pg.screenshot(path="grid.png", full_page=True)
    b.close()
print("ok")
