"""GitHub-hosted emulator. No credentials, account creation, or order submission."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=45)


def screen():
    adb('shell', 'uiautomator', 'dump', '/sdcard/bwrcart.xml')
    tree = ET.fromstring(adb('exec-out', 'cat', '/sdcard/bwrcart.xml'))
    return list(tree.iter('node'))


def find(label, attempts=10, scroll=False):
    for _ in range(attempts):
        nodes = screen()
        for node in nodes:
            if label in (node.get('text'), node.get('content-desc')):
                left, top, right, bottom = map(int, re.findall(r'\d+', node.get('bounds')))
                if right > left and bottom > top:
                    print('Found', label)
                    return ((left + right) // 2, (top + bottom) // 2)
        if scroll and any('Explore' in n.get('text', '') for n in nodes):
            adb('shell', 'input', 'swipe', 540, 1550, 540, 970, 500)
        time.sleep(1)
    raise AssertionError(f'Missing {label}. Visible labels: {[x.get("text") for x in nodes if x.get("text")]}')


def tap(label, **kwargs):
    adb('shell', 'input', 'tap', *find(label, **kwargs))
    time.sleep(1)


def capture(name):
    Path('screens').mkdir(exist_ok=True)
    Path('screens', name + '.png').write_bytes(adb('exec-out', 'screencap', '-p'))


def launch(app, suffix, expected):
    assert b'Success' in adb('install', '-r', f'dist-apks/BwrCart-{app}.apk')
    adb('shell', 'monkey', '-p', f'in.bwrcart.app.{suffix}', '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(4)
    find(expected)
    capture(app)


try:
    adb('shell', 'wm', 'size', '1080x2160')
    adb('shell', 'wm', 'density', 420)
    launch('Rider', 'partner', 'Partner Sign In')
    launch('Admin', 'admin', 'Admin Sign In')
    launch('Customer', 'customer', 'Where should we deliver?')
    adb('shell', 'input', 'keyevent', 'BACK')
    find('Search filters')
    capture('Home')
    tap('Search filters')
    find('Find food & groceries')
    capture('Search')
    adb('shell', 'input', 'keyevent', 'BACK')
    tap('Add item', attempts=16, scroll=True)
    tap('Open Cart')
    find('Your Cart')
    capture('Cart')
    tap('Proceed to Checkout')
    find('Checkout')
    find('Sign in required')
    capture('Checkout')
    tap('Sign In')
    adb('shell', 'input', 'keyevent', 'BACK')
    find('Checkout')
    print('All three apps launched. Public catalog, search, cart and checkout navigation passed.')
except Exception:
    capture('failure')
    print(adb('logcat', '-b', 'crash', '-d', '-t', '60').decode(errors='replace'))
    raise
