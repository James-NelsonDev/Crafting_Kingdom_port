#!/usr/bin/env python3
"""A stub of the server contracts the port speaks, for testing without a real server.

Nothing here is deployed. It answers exactly as the contracts say so the client can be checked
end to end:

    GET  /scores?game=<slug>    the board
    POST /scores                a score, exactly four keys
    GET  /chat?game=&since=     chat lines newer than since
    POST /chat                  a chat line
    GET  /server?game=          players, ping, uptime, message of the day, features
    POST /motd                  the message of the day, staff only
    POST /staff                 a staff action on another player

Errors are always {"ok": false, "code": "..."}. Every request is appended to requests.log so a
test can check exactly what the client sent.
"""
import json
import re
import sys
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlparse, parse_qs

GAMES = {
    "crafting-kingdom": {"order": "high", "min": 0, "max": 1000000000000, "unit": "gold held at once"},
}
UUID4 = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
STAFF = ("admin", "developer", "manager")
FEATURES = ["chat", "leaderboard", "saves", "trading"]

board = {}            # slug -> [{"name", "value"}]
messages = []         # chat: [{"id", "name", "rank", "text", "ts"}]
motd = {"text": ""}
RANKS = {"Admin One": "admin", "Dev Two": "developer", "Manager Three": "manager"}
banned = set()
disabled = {}         # name -> set of features taken away
warnings = {}         # name -> count
seen_names = set()
START = time.time()

# one line already on the server, as if another player had spoken before this client connected
messages.append({"id": 1, "name": "Manager Three", "rank": "manager", "text": "good evening",
                 "ts": int(time.time())})
seen_names.add("Manager Three")


def ranked(slug):
    rows = sorted(board.get(slug, []), key=lambda r: -r["value"] if GAMES[slug]["order"] == "high" else r["value"])
    out, last_value, rank = [], None, 0
    for i, row in enumerate(rows[:10]):
        if row["value"] != last_value:
            rank, last_value = i + 1, row["value"]
        out.append({"rank": rank, "name": row["name"], "value": row["value"]})
    return out


def board_object(slug):
    return {"ok": True, "game": slug, "order": GAMES[slug]["order"],
            "unit": GAMES[slug]["unit"], "top": ranked(slug)}


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def record(self, method, body=None):
        with open("requests.log", "a") as f:
            f.write(json.dumps({"method": method, "path": self.path, "body": body,
                                "content_type": self.headers.get("Content-Type")}) + "\n")

    def send_json(self, code, obj):
        payload = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def fail(self, code, why):
        self.send_json(code, {"ok": False, "code": why})

    def body(self):
        length = int(self.headers.get("Content-Length", "0"))
        return self.rfile.read(length).decode()

    def json_body(self):
        if self.headers.get("Content-Type") != "application/json":
            self.fail(415, "BAD_CONTENT_TYPE")
            return None
        try:
            data = json.loads(self.body())
        except Exception:
            self.fail(400, "BAD_JSON")
            return None
        if not isinstance(data, dict):
            self.fail(400, "BAD_FIELDS")
            return None
        return data

    # ---- GET ---------------------------------------------------------------------------------
    def do_GET(self):
        self.record("GET")
        u = urlparse(self.path)
        q = parse_qs(u.query)
        slug = (q.get("game") or [""])[0]
        if u.path in ("/scores", "/chat", "/server") and slug not in GAMES:
            return self.fail(404, "UNKNOWN_GAME")
        if u.path == "/scores":
            return self.send_json(200, board_object(slug))
        if u.path == "/chat":
            since = int((q.get("since") or ["0"])[0])
            return self.send_json(200, {"ok": True, "messages": [m for m in messages if m["id"] > since]})
        if u.path == "/server":
            players = [{"name": n, "rank": RANKS.get(n, "player")} for n in seen_names]
            return self.send_json(200, {"ok": True, "players": players, "ping_ms": 12,
                                        "uptime_s": int(time.time() - START), "motd": motd["text"],
                                        "features": FEATURES})
        return self.fail(404, "NOT_FOUND")

    # ---- POST --------------------------------------------------------------------------------
    def do_POST(self):
        u = urlparse(self.path)
        if u.path == "/scores":
            return self.post_score()
        if u.path == "/chat":
            return self.post_chat()
        if u.path == "/motd":
            return self.post_motd()
        if u.path == "/staff":
            return self.post_staff()
        self.record("POST")
        return self.fail(404, "NOT_FOUND")

    def post_score(self):
        data = self.json_body()
        if data is None:
            return
        self.record("POST", data)
        if set(data.keys()) != {"game", "name", "value", "device_id"}:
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
        if value < GAMES[slug]["min"] or value > GAMES[slug]["max"]:
            return self.fail(400, "VALUE_OUT_OF_RANGE")
        rows = board.setdefault(slug, [])
        previous_best = max([r["value"] for r in rows] or [-1])
        rows.append({"name": name, "value": value})
        top = ranked(slug)
        mine = [r for r in top if r["name"] == name and r["value"] == value]
        out = board_object(slug)
        out.update({"rank": mine[0]["rank"] if mine else None,
                    "best": max(r["value"] for r in rows),
                    "improved": value > previous_best, "retained": True})
        self.send_json(200, out)

    def post_chat(self):
        data = self.json_body()
        if data is None:
            return
        self.record("POST", data)
        if not {"game", "name", "device_id", "text"} <= set(data.keys()):
            return self.fail(400, "BAD_FIELDS")
        if data["game"] not in GAMES:
            return self.fail(404, "UNKNOWN_GAME")
        name, text = data["name"], data["text"]
        if not isinstance(name, str) or not isinstance(text, str) or not text:
            return self.fail(400, "BAD_FIELDS")
        seen_names.add(name)
        if name in banned:
            return self.fail(403, "BANNED")
        if "chat" in disabled.get(name, set()):
            return self.fail(403, "FEATURE_DISABLED")
        messages.append({"id": len(messages) + 1, "name": name, "rank": RANKS.get(name, "player"),
                         "text": text, "ts": int(time.time())})
        return self.send_json(200, {"ok": True, "id": messages[-1]["id"]})

    def post_motd(self):
        data = self.json_body()
        if data is None:
            return
        self.record("POST", data)
        if not {"game", "name", "device_id", "text"} <= set(data.keys()):
            return self.fail(400, "BAD_FIELDS")
        name, text = data["name"], data["text"]
        if not isinstance(name, str) or not isinstance(text, str) or not text:
            return self.fail(400, "BAD_FIELDS")
        seen_names.add(name)
        if RANKS.get(name, "player") not in STAFF:
            return self.fail(403, "FORBIDDEN")
        motd["text"] = text
        return self.send_json(200, {"ok": True})

    def post_staff(self):
        data = self.json_body()
        if data is None:
            return
        self.record("POST", data)
        if not {"game", "name", "device_id", "action", "target"} <= set(data.keys()):
            return self.fail(400, "BAD_FIELDS")
        if data["game"] not in GAMES:
            return self.fail(404, "UNKNOWN_GAME")
        who, rank = data["name"], RANKS.get(data["name"], "player")
        action, target, value = data["action"], data["target"], data.get("value", "")
        if rank not in STAFF:
            return self.fail(403, "FORBIDDEN")
        seen_names.add(target)
        if action in ("promote", "demote", "ban") and rank not in ("admin", "developer"):
            return self.fail(403, "FORBIDDEN")
        if action == "promote":
            if value not in ("admin", "manager", "developer"):
                return self.fail(400, "BAD_VALUE")
            RANKS[target] = value
        elif action == "demote":
            RANKS[target] = "player"
        elif action == "kick":
            pass
        elif action == "ban":
            banned.add(target)
        elif action == "tempban":
            try:
                int(value)
            except Exception:
                return self.fail(400, "BAD_VALUE")
        elif action == "unban":
            banned.discard(target)
        elif action in ("disable_feature", "enable_feature"):
            if value not in FEATURES:
                return self.fail(400, "BAD_VALUE")
            if action == "disable_feature":
                disabled.setdefault(target, set()).add(value)
            else:
                disabled.setdefault(target, set()).discard(value)
        elif action == "warn":
            warnings[target] = warnings.get(target, 0) + 1
        elif action == "clear_warnings":
            warnings[target] = 0
        else:
            return self.fail(400, "BAD_ACTION")
        return self.send_json(200, {"ok": True, "action": action, "target": target,
                                    "rank": RANKS.get(target, "player"),
                                    "warnings": warnings.get(target, 0),
                                    "disabled": sorted(disabled.get(target, set())),
                                    "banned": target in banned})


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8765
    HTTPServer(("127.0.0.1", port), Handler).serve_forever()
