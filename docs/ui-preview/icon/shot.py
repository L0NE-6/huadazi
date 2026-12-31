from playwright.sync_api import sync_playwright
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={"width":1320,"height":560}, device_scale_factor=2)
    pg.goto("file://"+__import__("os").path.abspath("preview.html"))
    pg.wait_for_timeout(400)
    pg.screenshot(path="preview.png")
    b.close()
print("ok")
