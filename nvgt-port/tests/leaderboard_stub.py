#!/usr/bin/env python3
"""A stub of the leaderboard contract, for testing the client without a real server.

It is not part of the game and nothing here is deployed. It answers exactly as the contract says so
that the client can be checked end to end:

    GET  /scores?game=<slug>   -> {"ok":true,"game","order","unit","top":[{"rank","name","value"}]}
    POST /scores               -> the board plus rank, best, improved, retained
    errors                     -> {"ok":false,"code":"..."}

Every request is appended to requests.log so the test can check what the client actually sent.
"""
import json
import re
import sys
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlparse, parse_qs

GAMES = {
    "crafting-kingdom": {"order": "high", "min": 0, "max": 1000000000000, "unit": "gold held at once"},
}
UUID4 = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")

board = {}          # slug -> list of {"name", "value"}


def ranked(slug):
    rows = sorted(board.get(slug, []), key=lambda r: -r["value"] if GAMES[slug]["order"] == "high" else r["value"])
    out = []
    last_value = None
    rank = 0
    for i, row in enumerate(rows[:10]):
        if row["value"] != last_value:
            rank = i + 1
            last_value = row["value"]
        out.append({"rank": rank, "name": row["name"], "value": row["value"]})
    return out


def board_object(slug):
    return {"ok": True, "game": slug, "order": GAMES[slug]["order"], "unit": GAMES[slug]["unit"], "top": ranked(slug)}


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def record(self, method, body=None, headers=None):
        with open("requests.log", "a") as f:
            f.write(json.dumps({"method": method, "path": self.path, "body": body,
                                "content_type": (headers or {}).get("Content-Type")}) + "\n")

    def send_json(self, code, obj, extra_headers=None):
        payload = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        for k, v in (extra_headers or {}).items():
            self.send_header(k, v)
        self.end_headers()
        self.wfile.write(payload)

    def fail(self, code, why):
        self.send_json(code, {"ok": False, "code": why})

    def do_GET(self):
        self.record("GET")
        u = urlparse(self.path)
        if u.path != "/scores":
            return self.fail(404, "NOT_FOUND")
        slug = (parse_qs(u.query).get("game") or [""])[0]
        if slug not in GAMES:
            return self.fail(404, "UNKNOWN_GAME")
        self.send_json(200, board_object(slug))

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length).decode()
        self.record("POST", raw, dict(self.headers))
        u = urlparse(self.path)
        if u.path != "/scores":
            return self.fail(404, "NOT_FOUND")
        if self.headers.get("Content-Type") != "application/json":
            return self.fail(415, "BAD_CONTENT_TYPE")
        try:
            data = json.loads(raw)
        except Exception:
            return self.fail(400, "BAD_JSON")
        if not isinstance(data, dict) or set(data.keys()) != {"game", "name", "value", "device_id"}:
            return self.fail(400, "BAD_FIELDS")
        slug = data["game"]
        if slug not in GAMES:
            return self.fail(404, "UNKNOWN_GAME")
        name = data["name"]
        if not isinstance(name, str) or not (1 <= len(name) <= 24) or not re.match(r"^[A-Za-z0-9]", name) \
                or any(ord(c) < 32 or ord(c) == 127 for c in name):
            return self.fail(400, "BAD_NAME")
        if not isinstance(data["device_id"], str) or not UUID4.match(data["device_id"]):
            return self.fail(400, "BAD_DEVICE")
        value = data["value"]
        if not isinstance(value, int) or isinstance(value, bool):
            return self.fail(400, "BAD_VALUE")
        cfg = GAMES[slug]
        if value < cfg["min"] or value > cfg["max"]:
            return self.fail(400, "VALUE_OUT_OF_RANGE")
        previous_best = max([r["value"] for r in board.get(slug, [])] or [-1])
        rows = board.setdefault(slug, [])
        improved = value > previous_best
        rows.append({"name": name, "value": value})
        top = ranked(slug)
        mine = [r for r in top if r["name"] == name and r["value"] == value]
        out = board_object(slug)
        out.update({"rank": mine[0]["rank"] if mine else None, "best": max([r["value"] for r in rows]),
                    "improved": improved, "retained": True})
        self.send_json(200, out)


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8765
    HTTPServer(("127.0.0.1", port), Handler).serve_forever()
