#!/usr/bin/env python3
"""
Downloads public-domain (CC0) photos for the vProfile sample posts.

Photos come from Openverse (https://openverse.org), filtered to license=cc0, so no
attribution is required; we still record every source in photos.json and CREDITS.md.

  python fetch_photos.py --search      # search Openverse, write photos.json, download
  python fetch_photos.py               # re-download exactly the photos listed in photos.json

Pictures are saved, already shrunk, in .cache/photos/ (not committed to git).
"""
import argparse
import io
import json
import os
import sys
import time
import urllib.parse
import urllib.request

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
CACHE = os.path.join(HERE, ".cache", "photos")
MANIFEST = os.path.join(HERE, "photos.json")
UA = "vprofile-seed-generator/1.0 (educational demo data; https://github.com/hkhcoder/vprofile)"
MAX_WIDTH = 800
QUALITY = 72

# topic -> Openverse search terms; the topic name is used to pick a matching caption
TOPICS = {
    "mountains": "mountains",
    "beach": "beach sunset",
    "city": "city skyline night",
    "workspace": "laptop",
    "coffee": "latte coffee",
    "datacenter": "data center servers",
    "forest": "forest",
    "lake": "lake reflection",
    "dog": "dog",
    "cat": "cat",
    "food": "food",
    "train": "train",
    "travel": "airplane window",
    "snow": "snow",
    "autumn": "autumn",
    "books": "bookstore",
    "bike": "bicycle",
    "flowers": "flowers",
    "waterfall": "waterfall",
    "sunset": "sunset",
    "camping": "camping tent",
    "ocean": "ocean waves",
    "desert": "desert dunes",
    "street": "street night",
}
PER_TOPIC = 6

# Photos rejected after looking at them (old engravings, near-duplicates, people in focus,
# unsuitable). A new --search skips them.
REJECTED = os.path.join(HERE, "photos-rejected.json")
EXCLUDE = set(json.load(open(REJECTED, encoding="utf-8"))) if os.path.exists(REJECTED) else set()


def http_get(url, accept_json=False):
    req = urllib.request.Request(url, headers={"User-Agent": UA,
                                               "Accept": "application/json" if accept_json else "*/*"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def download_url(item):
    """A reasonably small version of the picture to download."""
    url = item["url"]
    if "upload.wikimedia.org/wikipedia/commons/" in url and "/thumb/" not in url:
        # https://upload.wikimedia.org/wikipedia/commons/a/ab/Name.jpg
        #   -> https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Name.jpg/960px-Name.jpg
        head, name = url.rsplit("/", 1)
        prefix = head.replace("/wikipedia/commons/", "/wikipedia/commons/thumb/")
        if item.get("width", 0) > 960:
            return prefix + "/" + name + "/960px-" + name
    return url


def search():
    chosen = []
    seen = set()
    for topic, query in TOPICS.items():
        results = []
        for page in (1, 2):  # anonymous API clients get at most 20 results per page
            params = urllib.parse.urlencode({"q": query, "license": "cc0", "page_size": 20, "page": page,
                                             "mature": "false", "category": "photograph",
                                             "source": "wikimedia,flickr"})
            results += json.loads(http_get("https://api.openverse.org/v1/images/?" + params,
                                           accept_json=True)).get("results", [])
            time.sleep(1)
        picked = 0
        for r in results:
            if picked >= PER_TOPIC:
                break
            if r["id"] in seen or r["id"] in EXCLUDE or r.get("source") not in ("wikimedia", "flickr"):
                continue
            w, h = r.get("width") or 0, r.get("height") or 0
            if w < 800 or h == 0 or not 1.2 <= w / h <= 2.0 or not r["url"].lower().split("?")[0].endswith((".jpg", ".jpeg")):
                continue
            item = {"id": r["id"], "topic": topic, "title": r.get("title") or "", "creator": r.get("creator") or "",
                    "source": r["source"], "license": r["license"], "landing": r.get("foreign_landing_url") or "",
                    "url": r["url"], "width": r.get("width") or 0}
            if fetch(item):
                chosen.append(item)
                seen.add(r["id"])
                picked += 1
        print(f"{topic:12s} {picked} photos", flush=True)
        time.sleep(1)
    # a new search replaces the manifest: review the pictures again before using it
    with open(MANIFEST, "w", encoding="utf-8") as f:
        json.dump(chosen, f, indent=1, ensure_ascii=False)
    print(f"wrote {len(chosen)} photos to photos.json")


def fetch(item):
    path = os.path.join(CACHE, item["id"] + ".jpg")
    if os.path.exists(path):
        return True
    try:
        raw = http_get(download_url(item))
        im = Image.open(io.BytesIO(raw)).convert("RGB")
    except Exception as e:  # noqa: BLE001 - skip anything that fails to download or decode
        print(f"  skip {item['id']}: {e}", file=sys.stderr)
        return False
    if im.width > MAX_WIDTH:
        im = im.resize((MAX_WIDTH, round(im.height * MAX_WIDTH / im.width)), Image.LANCZOS)
    os.makedirs(CACHE, exist_ok=True)
    im.save(path, "JPEG", quality=QUALITY, optimize=True, progressive=True)
    time.sleep(0.3)
    return True


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--search", action="store_true", help="search Openverse again and rewrite photos.json")
    args = ap.parse_args()
    os.makedirs(CACHE, exist_ok=True)
    if args.search or not os.path.exists(MANIFEST):
        search()
    else:
        items = json.load(open(MANIFEST, encoding="utf-8"))
        ok = sum(1 for it in items if fetch(it))
        print(f"{ok}/{len(items)} photos in {CACHE}")


if __name__ == "__main__":
    main()
