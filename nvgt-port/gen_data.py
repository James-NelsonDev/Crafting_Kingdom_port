#!/usr/bin/env python3
"""Turn the port's gamedata.json into an NVGT include.

The JSON is the source of truth and stays in the repository; this script only changes its shape so
the NVGT build can read it without a JSON parser at startup. Run it whenever gamedata.json changes:

    python3 gen_data.py ../Crafting_Kingdom_port/app/src/main/assets/gamedata.json ck_data.nvgt
"""
import json
import sys


def q(text):
    return '"' + str(text).replace('\\', '\\\\').replace('"', '\\"') + '"'


def main():
    src = sys.argv[1] if len(sys.argv) > 1 else "gamedata.json"
    out = sys.argv[2] if len(sys.argv) > 2 else "ck_data.nvgt"
    d = json.load(open(src))
    lines = []
    a = lines.append
    a("// ck_data.nvgt - the game tables, generated from gamedata.json by gen_data.py.")
    a("// Do not edit by hand: change the JSON and run the generator.")
    a("// The tables are the ones read out of the original game, as the Android port ships them.")
    a("")
    a("const int CK_PRODUCT_COUNT = %d;" % len(d["products"]))
    a("const int CK_SITE_COUNT = %d;" % len(d["locations"]))
    a("const int CK_BOOST_COUNT = %d;" % len(d["boosts"]))
    a("const int CK_QUEST_COUNT = %d;" % len(d["quests"]))
    a("const int CK_ESTATE_COUNT = %d;" % len(d["homesteadLevels"]))
    a("")
    a("CkProduct[] ck_products;")
    a("CkSite[] ck_sites;")
    a("CkPriceTable[] ck_price_tables;")
    a("CkBoost[] ck_boosts;")
    a("CkQuest[] ck_quests;")
    a("CkEstate[] ck_estates;")
    a("dictionary ck_site_index;   // site name -> position in ck_sites")
    a("dictionary ck_product_index;   // product name -> position in ck_products")
    a("dictionary ck_quest_index;   // quest id -> position in ck_quests")
    a("dictionary ck_boost_index;   // boost id -> position in ck_boosts")
    a("dictionary ck_price_index;   // site name -> position in ck_price_tables")
    a("")
    a("void ck_add_product(int id, const string &in name, const string &in display, const string &in location, int64 sale, int64 recipe_price, bool needs_recipe, int time_sec) {")
    a("\tCkProduct p;")
    a("\tp.id = id; p.name = name; p.display = display; p.location = location;")
    a("\tp.sale = sale; p.recipe_price = recipe_price; p.needs_recipe = needs_recipe; p.time_sec = time_sec;")
    a("\tck_products.insert_last(p);")
    a("}")
    a("")
    a("void ck_add_ingredient(const string &in name, int count) {")
    a("\tck_products[ck_products.length() - 1].ing_name.insert_last(name);")
    a("\tck_products[ck_products.length() - 1].ing_count.insert_last(count);")
    a("}")
    a("")
    a("void ck_add_quest(const string &in id, const string &in group, int index, const string &in task_type, const string &in task_product, int64 task_value, const string &in reward_type, int64 reward_value, const string &in affected_product, const string &in affected_location) {")
    a("\tCkQuest q;")
    a("\tq.id = id; q.group = group; q.index = index; q.task_type = task_type; q.task_product = task_product; q.task_value = task_value;")
    a("\tq.reward_type = reward_type; q.reward_value = reward_value; q.affected_product = affected_product; q.affected_location = affected_location;")
    a("\tck_quests.insert_last(q);")
    a("}")
    a("")
    a("void ck_data_init() {")
    a("\tck_products.resize(0); ck_sites.resize(0); ck_price_tables.resize(0);")
    a("\tck_boosts.resize(0); ck_quests.resize(0); ck_estates.resize(0);")
    # sites
    for s in d["locations"]:
        a('\t{ CkSite site; site.id = %d; site.name = %s; site.unlock = %d; site.building_price = %d; site.automation_price = %d; site.default_buildings = %d; site.requires_recipes = %s;'
          % (s["id"], q(s["name"]), s["unlockPrice"], s["buildingPrice"], s["automationPrice"], s["defaultBuildings"], "true" if s.get("requiresRecipes") else "false"))
        a("\tck_sites.insert_last(site); }")
    # products
    for p in d["products"]:
        a('\tck_add_product(%d, %s, %s, %s, %d, %d, %s, %d);'
          % (p["id"], q(p["name"]), q(p.get("display", p["name"])), q(p["location"]), p["salePrice"], p.get("recipePrice", 0),
             "true" if p.get("needsRecipe") else "false", p["productionTimeSec"]))
        for ing in p.get("ingredients", []):
            if isinstance(ing, dict):
                a('\tck_add_ingredient(%s, %d);' % (q(ing.get("product")), ing.get("count", 0)))
            else:
                a('\tck_add_ingredient(%s, %d);' % (q(ing[0]), ing[1]))
    # price tables
    for t in d["priceTables"]:
        a('\t{ CkPriceTable pt; pt.location = %s;' % q(t["location"]))
        a('\tpt.building.resize(0); pt.automation.resize(0);')
        for v in t["buildingPrices"]:
            a("\tpt.building.insert_last(%d);" % v)
        for v in t["automationPrices"]:
            a("\tpt.automation.insert_last(%d);" % v)
        a("\tck_price_tables.insert_last(pt); }")
    # boosts
    for b in d["boosts"]:
        a('\t{ CkBoost bo; bo.id = %s; bo.reward_type = %s; bo.value = %d; bo.affected_product = %s; bo.affected_location = %s; bo.requirement = %s; bo.required_location = %s; bo.required_product = %s; bo.required_value = %d; bo.locked_at_start = %s;'
          % (q(b["id"]), q(b["rewardType"]), b["value"], q(b.get("affectedProduct", "None")), q(b.get("affectedLocation", "None")),
             q(b.get("requirement", "None")), q(b.get("requiredLocation", "None")), q(b.get("requiredProduct", "None")),
             b.get("requiredValue", 0), "true" if b.get("lockedAtStart") else "false"))
        a("\tck_boosts.insert_last(bo); }")
    # quests
    for qq in d["quests"]:
        a('\tck_add_quest(%s, %s, %d, %s, %s, %d, %s, %d, %s, %s);'
          % (q(qq["id"]), q(qq["group"]), qq["indexInGroup"], q(qq["taskType"]), q(qq.get("taskProduct", "None")),
             qq["taskValue"], q(qq["rewardType"]), qq["rewardValue"], q(qq.get("affectedProduct", "None")),
             q(qq.get("affectedLocation", "None"))))
    # estate
    for e in d["homesteadLevels"]:
        a("\t{ CkEstate es; es.level = %d;" % e["level"])
        a("\tes.req_names.resize(0); es.req_counts.resize(0);")
        for n in e["requiredProducts"]:
            a("\tes.req_names.insert_last(%s);" % q(n))
        for c in e["requiredCounts"]:
            a("\tes.req_counts.insert_last(%d);" % c)
        a("\tck_estates.insert_last(es); }")
    a("\tfor (uint i = 0; i < ck_sites.length(); i++) ck_site_index.set(ck_sites[i].name, int(i));")
    a("\tfor (uint i = 0; i < ck_products.length(); i++) ck_product_index.set(ck_products[i].name, int(i));")
    a("\tfor (uint i = 0; i < ck_quests.length(); i++) ck_quest_index.set(ck_quests[i].id, int(i));")
    a("\tfor (uint i = 0; i < ck_boosts.length(); i++) ck_boost_index.set(ck_boosts[i].id, int(i));")
    a("\tfor (uint i = 0; i < ck_price_tables.length(); i++) ck_price_index.set(ck_price_tables[i].location, int(i));")
    a("}")
    a("")
    open(out, "w").write("\n".join(lines))
    print("wrote", out, len(lines), "lines")


if __name__ == "__main__":
    main()
