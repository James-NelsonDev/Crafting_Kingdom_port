#!/usr/bin/env python3
"""Caps the sell ladders at what the factory can actually make.

Every sell chain asks for the same 2,000,000 units at its top step, whatever the good: Logs at
43,200 an hour and Reliquary at 41.8 an hour were asked for the same number. At the best factory
the game allows, the last step of Reliquary was 1,993 days of continuous production, Crown 810.
Targets like that are not long, they are unreachable.

The rule here is the one in the round two brief: a step's target is capped at the product's
maximum sustainable rate times a budget of hours, and never raised.

    cap(product, step) = min(existing target, maxRate(product) * hours[step])

Steps 0 to 3 (100, 1,000, 5,000, 10,000) are untouched. Steps 4 to 13 get 2, 4, 8, 16, 24, 32,
48, 64, 96 and 128 hours, so a whole chain is 422 hours of factory time, about 18 days of
continuous play. Raw goods keep their 2,000,000: Logs at 43,200 an hour reaches the cap in 46
hours, so their targets are already reachable and the cap never touches them.

MAXIMUM SUSTAINABLE RATE

The rate is what the whole factory can turn out if it makes nothing but that one good. The
factory is 36 slots at each of the 8 sites (the ceiling the slot tables end at). To make one
Reliquary you need one Throne, two Diamonds and two Gold, and so on down the tree, so the number
of units of every good the factory must make per unit of the target is its recipe explosion:

    need(target) = 1,  need(ingredient) += need(product) * count

Then each site's slots are spent on the goods made there, and the slowest site is the ceiling:

    rate = min over sites of  (36 slots * 3600 s) / sum(need(good) * time(good) for good at site)

The rate is rounded to one decimal place, which is what makes the brief's worked examples come
out: Crown 102.9 an hour, so its top step is 13,171; Reliquary 41.8, so 5,350; Meat 12,960, so
1,658,880.

Run it after changing any production time, recipe or site capacity:

    python3 scripts/sell_caps.py                       # rewrite the data
    python3 scripts/sell_caps.py --check               # fail if the data is out of date
    python3 scripts/sell_caps.py --print               # show the rates, change nothing

Then regenerate the Windows port's tables from the same JSON:

    python3 nvgt-port/gen_data.py app/src/main/assets/gamedata.json nvgt-port/ck_data.nvgt

Only the standard library is used, so this runs anywhere the game's data does.
"""

import json
import sys

DATA = "app/src/main/assets/gamedata.json"

# the factory the rate is measured against: 36 slots at every site, the end of the slot tables
FACTORY_SLOTS = 36
SECONDS_PER_HOUR = 3600

# hours of factory time each step of a chain is allowed, for steps 4 to 13
HOURS = [2, 4, 8, 16, 24, 32, 48, 64, 96, 128]
FIRST_CAPPED_STEP = 4
LAST_STEP = 13

def depth_of(products):
    """How deep a good sits in its chain: 0 for a raw good."""
    depth = {}

    def walk(name):
        if name in depth:
            return depth[name]
        ingredients = products[name]["ingredients"]
        if not ingredients:
            depth[name] = 0
            return 0
        depth[name] = 1 + max(walk(i["product"]) for i in ingredients)
        return depth[name]

    for name in products:
        walk(name)
    return depth


def need_per_unit(products, target, order):
    """Units of every good the factory must make to finish one unit of `target`."""
    need = {name: 0.0 for name in products}
    need[target] = 1.0
    for name in order:
        if need[name] == 0:
            continue
        for ingredient in products[name]["ingredients"]:
            need[ingredient["product"]] += need[name] * ingredient["count"]
    return need


def max_rate(products, sites, target, order):
    """The most of one good the whole factory can make an hour, as a float."""
    need = need_per_unit(products, target, order)
    slowest = None
    for site in sites:
        seconds = sum(need[p["name"]] * p["productionTimeSec"]
                      for p in products.values() if p["location"] == site)
        if seconds <= 0:
            continue
        rate = FACTORY_SLOTS * SECONDS_PER_HOUR / seconds
        if slowest is None or rate < slowest:
            slowest = rate
    return 0.0 if slowest is None else slowest


def cap_for(rate, step):
    """The most a step may ask for at that rate.

    The rate goes to one decimal place and the hours are counted in tenths, so the cap is whole
    number arithmetic: 102.9 an hour for 128 hours is 13,171, and GameState.sellCap in the game
    arrives at the same number the same way.
    """
    tenths = int(round(rate * 10))
    return tenths * HOURS[step - FIRST_CAPPED_STEP] // 10


def main(argv):
    path = DATA
    mode = "write"
    for arg in argv[1:]:
        if arg == "--check":
            mode = "check"
        elif arg == "--print":
            mode = "print"
        elif arg.startswith("-"):
            print("unknown option " + arg, file=sys.stderr)
            return 2
        else:
            path = arg

    with open(path, encoding="utf-8") as handle:
        text = handle.read()
    data = json.loads(text)

    products = {p["name"]: p for p in data["products"]}
    sites = [t["location"] for t in data["priceTables"]]
    depth = depth_of(products)
    order = sorted(products, key=lambda name: -depth[name])

    rates = {name: max_rate(products, sites, name, order) for name in products}

    changes = []
    for quest in data["quests"]:
        if quest.get("taskType") != "MinSold":
            continue
        step = quest.get("indexInGroup", -1)
        if step < FIRST_CAPPED_STEP or step > LAST_STEP:
            continue
        product = quest.get("taskProduct", "None")
        if product not in rates:
            continue
        old = quest["taskValue"]
        cap = cap_for(rates[product], step)
        new = min(old, cap)
        if new < 0:
            new = 0
        if new != old:
            quest["taskValue"] = new
            changes.append((product, step, old, new))

    rewritten = json.dumps(data, indent=1, ensure_ascii=False)

    if mode == "print":
        for name in sorted(products, key=lambda n: rates[n]):
            print("%-14s %10.2f an hour   top step %9d" % (name, rates[name],
                                                           cap_for(rates[name], LAST_STEP)))
        return 0

    if mode == "check":
        if rewritten != text:
            print("gamedata.json is out of date: run scripts/sell_caps.py", file=sys.stderr)
            return 1
        print("gamedata.json matches the caps: %d quests, nothing to change"
              % sum(1 for q in data["quests"] if q.get("taskType") == "MinSold"))
        return 0

    for product, step, old, new in sorted(changes, key=lambda c: (c[0], c[1])):
        print("%-14s step %2d  %9d -> %9d" % (product, step, old, new))

    with open(path, "w", encoding="utf-8") as handle:
        handle.write(rewritten)

    capped_steps = [q for q in data["quests"]
                    if q.get("taskType") == "MinSold"
                    and FIRST_CAPPED_STEP <= q.get("indexInGroup", -1) <= LAST_STEP]
    print("%d of %d sell steps capped, %d left as they were"
          % (len(changes), len(capped_steps), len(capped_steps) - len(changes)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
