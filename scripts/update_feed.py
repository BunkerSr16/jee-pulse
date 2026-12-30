#!/usr/bin/env python3
"""Best-effort notice collector for the official JEE and counselling portals."""
import hashlib
import html
import json
import re
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urljoin, urlparse, urldefrag
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
FEED = ROOT / "data" / "updates.json"
SOURCES = [
    ("JEE Main (NTA)", "https://jeemain.nta.nic.in/"),
    ("JEE Advanced (IIT)", "https://jeeadv.ac.in/"),
    ("JoSAA (counselling)", "https://josaa.nic.in/"),
]
DOMAINS = ("nta.nic.in", "nta.ac.in", "jeeadv.ac.in", "josaa.nic.in", "csab.nic.in", "cdnbbsr.s3waas.gov.in")
WORDS = re.compile(r"jee|admit|hall ticket|city intimation|answer key|response sheet|result|registration|application|correction|notice|schedule|seat allotment|counselling|counseling|brochure|eligibility|choice filling", re.I)

def now():
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")

class Links(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.links, self.href, self.text = [], None, []
    def handle_starttag(self, tag, attrs):
        if tag.lower() == "a":
            href = dict(attrs).get("href")
            if href:
                self.href, self.text = href, []
    def handle_data(self, data):
        if self.href is not None:
            self.text.append(data)
    def handle_endtag(self, tag):
        if tag.lower() == "a" and self.href is not None:
            self.links.append((self.href, " ".join(self.text)))
            self.href, self.text = None, []

def trusted(url):
    host = (urlparse(url).hostname or "").lower()
    return urlparse(url).scheme == "https" and any(host == d or host.endswith("." + d) for d in DOMAINS)

def collect(name, home):
    checked = now()
    req = Request(home, headers={"User-Agent": "Mozilla/5.0 (compatible; JEEPulse/1.0)", "Accept": "text/html,*/*"})
    with urlopen(req, timeout=25) as res:
        raw = res.read(4_000_000)
        page = raw.decode(res.headers.get_content_charset() or "utf-8", errors="replace")
    parser = Links()
    parser.feed(page)
    items = {}
    for href, title in parser.links:
        title = re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", title))).strip()
        if len(title) < 8 or not WORDS.search(title):
            continue
        url = urldefrag(urljoin(home, html.unescape(href)))[0]
        if not trusted(url):
            continue
        key = hashlib.sha256((name + "|" + url + "|" + title).encode()).hexdigest()[:20]
        items[key] = {"id": key, "source": name, "title": title[:240], "url": url, "publishedAt": None}
    return list(items.values()), {"name": name, "url": home, "status": "ok", "itemCount": len(items), "checkedAt": checked}

def main():
    try:
        previous = json.loads(FEED.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        previous = {"items": []}
    old = {x.get("id"): x for x in previous.get("items", []) if x.get("id")}
    all_items, health = {}, []
    for name, url in SOURCES:
        try:
            items, status = collect(name, url)
            health.append(status)
            for item in items:
                item["firstSeen"] = old.get(item["id"], {}).get("firstSeen", now())
                all_items[item["id"]] = item
        except Exception as exc:
            health.append({"name": name, "url": url, "status": "error", "itemCount": 0, "checkedAt": now(), "error": str(exc)[:180]})
    for key, item in old.items():
        all_items.setdefault(key, item)
    items = sorted(all_items.values(), key=lambda x: x.get("publishedAt") or x.get("firstSeen") or "", reverse=True)[:150]
    FEED.parent.mkdir(parents=True, exist_ok=True)
    FEED.write_text(json.dumps({"schemaVersion": 1, "generatedAt": now(), "sources": health, "items": items}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("Feed saved:", len(items), "notices; healthy sources:", sum(x["status"] == "ok" for x in health), "/ 3")

if __name__ == "__main__":
    main()